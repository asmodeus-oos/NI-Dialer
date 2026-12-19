package com.asmodeus.dialer.telephony

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.PowerManager
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import android.util.LruCache
import com.asmodeus.dialer.CallActivity
import com.jemcik.jemrec.capture.CaptureDaemon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActiveCallUiState(
    val hasCall: Boolean = false,
    val number: String = "",
    val callerName: String = "",
    val callerPhotoUri: String? = null,
    val state: Int = Call.STATE_DISCONNECTED,
    val connectTimeMillis: Long = 0L,
    val startedAtFallbackMillis: Long = 0L,
    val isMuted: Boolean = false,
    val isSpeaker: Boolean = false,
    val audioRoute: Int = CallAudioState.ROUTE_EARPIECE,
    val supportedAudioRoutes: Int = CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER,
    val isHeld: Boolean = false,
    val canHold: Boolean = false,
    val isRecording: Boolean = false,
    val hasSecondaryCall: Boolean = false,
    val secondaryCallerName: String = "",
)

object CallStateHolder {
    private val _state = MutableStateFlow(ActiveCallUiState())
    val state: StateFlow<ActiveCallUiState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    internal var service: AsmodeusInCallService? = null

    private val activeCalls = mutableListOf<Call>()
    private val resolvedInfoCache = LruCache<String, Pair<String, String?>>(128)
    private val wasAnsweredSet = HashSet<Call>()

    val currentCall: Call?
        get() = activeCalls.firstOrNull {
            val st = it.details.state
            st == Call.STATE_ACTIVE || st == Call.STATE_RINGING || st == Call.STATE_DIALING || st == Call.STATE_CONNECTING
        } ?: activeCalls.firstOrNull()

    private fun resolveCallerInfo(context: Context?, number: String, displayFromDetails: String?): Pair<String, String?> {
        if (number.isBlank() || context == null) {
            return (displayFromDetails?.takeIf { it.isNotBlank() } ?: number) to null
        }
        resolvedInfoCache.get(number)?.let { return it }
        var foundName: String? = null
        var foundPhoto: String? = null
        runCatching {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME, ContactsContract.PhoneLookup.PHOTO_URI),
                null,
                null,
                null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    foundName = c.getString(0)
                    foundPhoto = c.getString(1)
                }
            }
        }
        val finalName = foundName?.takeIf { it.isNotBlank() }
            ?: displayFromDetails?.takeIf { it.isNotBlank() }
            ?: number
        val pair = finalName to foundPhoto
        resolvedInfoCache.put(number, pair)
        return pair
    }

    internal fun addCall(call: Call) {
        if (call !in activeCalls) activeCalls.add(call)
        syncState()
        enforceRecordingFilterRules(call)
    }

    private fun enforceRecordingFilterRules(call: Call) {
        val svc = service ?: return
        val num = call.details?.handle?.schemeSpecificPart.orEmpty()
        val norm = num.filter(Char::isDigit).takeLast(9)
        val (resolvedName, _) = resolveCallerInfo(svc, num, call.details?.callerDisplayName)
        val isKnownContact = resolvedName.isNotBlank() && resolvedName != num
        val prefs = svc.getSharedPreferences("asmodeus_prefs", Context.MODE_PRIVATE)
        val mode = prefs.getString("rec_filter_mode", "all") ?: "all"
        val recUnknown = prefs.getBoolean("rec_unknown_callers", true)
        val selectedSet = prefs.getStringSet("rec_selected_numbers", emptySet()) ?: emptySet()

        val shouldRecord = if (!isKnownContact) {
            recUnknown
        } else {
            when (mode) {
                "only_selected" -> norm.isNotEmpty() && norm in selectedSet
                "except_selected" -> norm.isEmpty() || norm !in selectedSet
                else -> true
            }
        }
        if (!shouldRecord) {
            scope.launch {
                runCatching { CaptureDaemon.skipCall(svc, true) }
            }
        }
    }

    internal fun removeCall(call: Call) {
        val wasRingingUnanswered = call !in wasAnsweredSet &&
            call.details?.callDirection == Call.Details.DIRECTION_INCOMING &&
            (call.details?.connectTimeMillis ?: 0L) == 0L
        val num = call.details?.handle?.schemeSpecificPart.orEmpty()
        val (name, _) = resolveCallerInfo(service, num, call.details?.callerDisplayName)

        activeCalls.remove(call)
        wasAnsweredSet.remove(call)
        syncState()

        if (wasRingingUnanswered && num.isNotBlank()) {
            service?.let { CallNotificationManager.showMissedCallNotification(it, name, num) }
        }
    }

    internal fun onCallStateChanged(call: Call, newState: Int) {
        if (newState == Call.STATE_ACTIVE) {
            wasAnsweredSet.add(call)
        }
        if (newState == Call.STATE_DISCONNECTED) {
            removeCall(call)
        } else {
            syncState()
        }
    }

    internal fun onAudioStateChanged(audioState: CallAudioState) {
        val cur = _state.value
        _state.value = cur.copy(
            isMuted = audioState.isMuted,
            isSpeaker = audioState.route == CallAudioState.ROUTE_SPEAKER,
            audioRoute = audioState.route,
            supportedAudioRoutes = audioState.supportedRouteMask,
        )
        service?.updateProximityLock()
        if (_state.value.hasCall) {
            service?.let { CallNotificationManager.showCallNotification(it, _state.value) }
        }
    }

    internal fun syncState() {
        // Prune any stale disconnected calls to prevent retaining Call instances
        activeCalls.removeAll { it.details.state == Call.STATE_DISCONNECTED }
        val primary = currentCall
        val svc = service
        if (primary == null) {
            _state.value = ActiveCallUiState()
            svc?.updateProximityLock()
            svc?.let {
                CallNotificationManager.cancelCallNotification(it)
                CallBubbleService.hide(it)
            }
            return
        }
        val secondary = activeCalls.firstOrNull { it != primary }
        val details = primary.details
        val num = details?.handle?.schemeSpecificPart.orEmpty()
        val (display, photoUri) = resolveCallerInfo(svc, num, details?.callerDisplayName)
        val secNum = secondary?.details?.handle?.schemeSpecificPart.orEmpty()
        val secName = secondary?.let { resolveCallerInfo(svc, secNum, it.details?.callerDisplayName).first }.orEmpty()

        val caps = details?.callCapabilities ?: 0
        val callState = primary.details.state
        val holdSupported = (caps and (Call.Details.CAPABILITY_HOLD or Call.Details.CAPABILITY_SUPPORT_HOLD)) != 0 ||
            callState == Call.STATE_ACTIVE || callState == Call.STATE_HOLDING

        val cur = _state.value
        val fallbackStart = cur.startedAtFallbackMillis.takeIf { it > 0L && cur.number == num } ?: System.currentTimeMillis()
        val next = cur.copy(
            hasCall = true,
            number = num,
            callerName = display,
            callerPhotoUri = photoUri,
            state = callState,
            connectTimeMillis = details?.connectTimeMillis?.takeIf { it > 0L } ?: cur.connectTimeMillis,
            startedAtFallbackMillis = fallbackStart,
            isHeld = callState == Call.STATE_HOLDING,
            canHold = holdSupported && (callState == Call.STATE_ACTIVE || callState == Call.STATE_HOLDING),
            hasSecondaryCall = secondary != null,
            secondaryCallerName = secName,
        )
        _state.value = next
        svc?.updateProximityLock()
        svc?.let { CallNotificationManager.showCallNotification(it, next) }
    }

    fun answer() {
        val c = currentCall ?: return
        wasAnsweredSet.add(c)
        c.answer(VideoProfile.STATE_AUDIO_ONLY)
        val optimistic = _state.value.copy(state = Call.STATE_ACTIVE)
        _state.value = optimistic
        service?.let { CallNotificationManager.showCallNotification(it, optimistic) }
    }

    fun rejectWithMessage(message: String) {
        currentCall?.reject(true, message)
    }

    fun disconnect() {
        val c = currentCall ?: return
        if (c.details.state == Call.STATE_RINGING) {
            c.reject(false, null)
        } else {
            c.disconnect()
        }
    }

    fun toggleMute(context: Context? = service) {
        val next = !_state.value.isMuted
        runCatching { service?.setMuted(next) }
        runCatching {
            val am = (context ?: service)?.getSystemService(AudioManager::class.java)
            am?.isMicrophoneMute = next
        }
        _state.value = _state.value.copy(isMuted = next)
        service?.let { CallNotificationManager.showCallNotification(it, _state.value) }
    }

    fun toggleSpeaker() {
        val nextRoute = if (_state.value.audioRoute == CallAudioState.ROUTE_SPEAKER) {
            if ((_state.value.supportedAudioRoutes and CallAudioState.ROUTE_BLUETOOTH) != 0) {
                CallAudioState.ROUTE_BLUETOOTH
            } else {
                CallAudioState.ROUTE_EARPIECE
            }
        } else {
            CallAudioState.ROUTE_SPEAKER
        }
        setAudioRoute(nextRoute)
    }

    @Suppress("DEPRECATION")
    fun setAudioRoute(route: Int) {
        val svc = service ?: return
        runCatching { svc.setAudioRoute(route) }
        _state.value = _state.value.copy(
            audioRoute = route,
            isSpeaker = route == CallAudioState.ROUTE_SPEAKER,
        )
        svc.updateProximityLock()
        CallNotificationManager.showCallNotification(svc, _state.value)
    }

    fun toggleHold() {
        val c = currentCall ?: return
        val st = c.details.state
        runCatching {
            if (st == Call.STATE_HOLDING) {
                c.unhold()
            } else if (st == Call.STATE_ACTIVE) {
                c.hold()
            }
        }
    }

    fun toggleRecording(context: Context) {
        val next = !_state.value.isRecording
        _state.value = _state.value.copy(isRecording = next)
        scope.launch {
            val ok = runCatching {
                if (next) {
                    CaptureDaemon.startOnDemand(context) != null
                } else {
                    CaptureDaemon.skipCall(context, true)
                }
            }.getOrDefault(false)
            if (!ok && next) {
                // Daemon may not be running yet; try ensuring it is up and retry once
                runCatching {
                    CaptureDaemon.ensureRunning(context)
                    val retryOk = CaptureDaemon.startOnDemand(context) != null
                    if (!retryOk) _state.value = _state.value.copy(isRecording = false)
                }.onFailure {
                    _state.value = _state.value.copy(isRecording = false)
                }
            }
        }
    }

    fun swapCalls() {
        val secondary = activeCalls.firstOrNull { it != currentCall } ?: return
        runCatching {
            if (secondary.details.state == Call.STATE_HOLDING) {
                secondary.unhold()
            } else {
                currentCall?.hold()
            }
        }
    }

    fun playDtmf(digit: Char) {
        val c = currentCall ?: return
        runCatching {
            c.playDtmfTone(digit)
            c.stopDtmfTone()
        }
    }
    internal fun clearAll() {
        activeCalls.clear()
        wasAnsweredSet.clear()
        _state.value = ActiveCallUiState()
    }
}

class AsmodeusInCallService : InCallService() {

    private var proximityWakeLock: PowerManager.WakeLock? = null

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            CallStateHolder.onCallStateChanged(call, state)
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            CallStateHolder.syncState()
        }
    }

    override fun onCreate() {
        super.onCreate()
        CallStateHolder.service = this
        CallNotificationManager.ensureChannels(this)
    }

    override fun onDestroy() {
        releaseProximityLock()
        CallNotificationManager.cancelCallNotification(this)
        CallBubbleService.hide(this)
        CallStateHolder.clearAll()
        CallStateHolder.service = null
        super.onDestroy()
    }

    @SuppressLint("WakelockTimeout")
    internal fun updateProximityLock() {
        val st = CallStateHolder.state.value
        val shouldHold = st.hasCall &&
            st.state != Call.STATE_RINGING &&
            st.audioRoute == CallAudioState.ROUTE_EARPIECE
        if (shouldHold) {
            runCatching {
                val pm = getSystemService(PowerManager::class.java) ?: return
                if (proximityWakeLock == null && pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                    proximityWakeLock = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "NIDialer:Proximity")
                }
                if (proximityWakeLock?.isHeld == false) {
                    proximityWakeLock?.acquire()
                }
            }
        } else {
            releaseProximityLock()
        }
    }

    private fun releaseProximityLock() {
        runCatching {
            if (proximityWakeLock?.isHeld == true) {
                proximityWakeLock?.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        if (audioState != null) {
            CallStateHolder.onAudioStateChanged(audioState)
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        call.registerCallback(callCallback)
        CallStateHolder.addCall(call)
        val intent = Intent(this, CallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(intent) }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callCallback)
        CallStateHolder.removeCall(call)
    }
}
