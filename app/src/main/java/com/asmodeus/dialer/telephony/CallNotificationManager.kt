package com.asmodeus.dialer.telephony

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telecom.Call
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import com.asmodeus.dialer.CallActivity
import com.asmodeus.dialer.MainActivity
import com.asmodeus.dialer.R

object CallNotificationManager {
    private const val TAG = "CallNotif"
    const val CHANNEL_INCOMING = "asmodeus_incoming_call"
    const val CHANNEL_ONGOING = "asmodeus_ongoing_call_v2"
    const val CHANNEL_MISSED = "asmodeus_missed_call"

    private const val NOTIF_ID_INCOMING = 4101
    private const val NOTIF_ID_ONGOING = 4102
    private const val NOTIF_ID_MISSED_BASE = 4200

    const val ACTION_ANSWER = "com.asmodeus.dialer.ACTION_ANSWER"
    const val ACTION_DECLINE = "com.asmodeus.dialer.ACTION_DECLINE"
    const val ACTION_HANGUP = "com.asmodeus.dialer.ACTION_HANGUP"
    const val ACTION_TOGGLE_MUTE = "com.asmodeus.dialer.ACTION_TOGGLE_MUTE"
    const val ACTION_TOGGLE_SPEAKER = "com.asmodeus.dialer.ACTION_TOGGLE_SPEAKER"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_INCOMING) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_INCOMING, "Incoming Calls", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Full-screen alerts for incoming phone calls"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            )
        }
        if (nm.getNotificationChannel(CHANNEL_ONGOING) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ONGOING, "Ongoing Calls", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Notification Center controls & status-bar chip during calls"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(null, null)
                    enableVibration(false)
                    enableLights(false)
                }
            )
        }
        if (nm.getNotificationChannel(CHANNEL_MISSED) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_MISSED, "Missed Calls", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Alerts for missed phone calls"
                }
            )
        }
    }

    private fun actionPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, CallNotificationActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun showCallNotification(context: Context, state: ActiveCallUiState) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val prefs = context.getSharedPreferences("asmodeus_prefs", Context.MODE_PRIVATE)
        val isRinging = state.state == Call.STATE_RINGING

        if (!isRinging && !prefs.getBoolean("ongoing_call_notif", true)) {
            nm.cancel(NOTIF_ID_INCOMING)
            nm.cancel(NOTIF_ID_ONGOING)
            return
        }

        // Always cancel the opposite ID so ColorOS/Android 13 SystemUI NEVER leaves Accept/Reject stuck!
        if (isRinging) {
            nm.cancel(NOTIF_ID_ONGOING)
        } else {
            nm.cancel(NOTIF_ID_INCOMING)
        }

        val callActivityIntent = Intent(context, CallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            100,
            callActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = state.callerName.ifBlank { state.number.ifBlank { "Unknown Caller" } }
        val callerPerson = Person.Builder().setName(title).setImportant(true).build()
        val subtitle = when (state.state) {
            Call.STATE_RINGING -> "Incoming call · ${state.number}"
            Call.STATE_DIALING, Call.STATE_CONNECTING -> "Dialing..."
            Call.STATE_HOLDING -> "On hold · Tap to return"
            Call.STATE_ACTIVE -> "Tap to return to call"
            else -> state.number
        }

        val style = if (isRinging) {
            NotificationCompat.CallStyle.forIncomingCall(
                callerPerson,
                actionPendingIntent(context, ACTION_DECLINE, 1),
                actionPendingIntent(context, ACTION_ANSWER, 2),
            )
        } else {
            NotificationCompat.CallStyle.forOngoingCall(
                callerPerson,
                actionPendingIntent(context, ACTION_HANGUP, 5),
            )
        }

        val builder = NotificationCompat.Builder(context, if (isRinging) CHANNEL_INCOMING else CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_ni_dialer_mono)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(contentPi)
            .setStyle(style)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(if (isRinging) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)

        if (isRinging) {
            builder.setFullScreenIntent(contentPi, true)
        } else {
            builder.setOnlyAlertOnce(true)
            if (state.connectTimeMillis > 0L && state.state == Call.STATE_ACTIVE) {
                builder.setWhen(state.connectTimeMillis).setUsesChronometer(true)
            }
            builder
                .addAction(0, if (state.isMuted) "Unmute" else "Mute", actionPendingIntent(context, ACTION_TOGGLE_MUTE, 3))
                .addAction(0, if (state.isSpeaker) "Earpiece" else "Speaker", actionPendingIntent(context, ACTION_TOGGLE_SPEAKER, 4))
        }

        val targetId = if (isRinging) NOTIF_ID_INCOMING else NOTIF_ID_ONGOING
        try {
            nm.notify(targetId, builder.build())
        } catch (t: Throwable) {
            Log.e(TAG, "CallStyle notification failed, falling back to standard notification", t)
            // Fallback for OEM ROMs where CallStyle throws or drops notification
            val fallback = NotificationCompat.Builder(context, if (isRinging) CHANNEL_INCOMING else CHANNEL_ONGOING)
                .setSmallIcon(R.drawable.ic_ni_dialer_mono)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setContentIntent(contentPi)
                .setOngoing(true)
                .setOnlyAlertOnce(!isRinging)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
            if (isRinging) {
                fallback
                    .setFullScreenIntent(contentPi, true)
                    .addAction(0, "Decline", actionPendingIntent(context, ACTION_DECLINE, 1))
                    .addAction(0, "Answer", actionPendingIntent(context, ACTION_ANSWER, 2))
            } else {
                if (state.connectTimeMillis > 0L && state.state == Call.STATE_ACTIVE) {
                    fallback.setWhen(state.connectTimeMillis).setUsesChronometer(true)
                }
                fallback
                    .addAction(0, if (state.isMuted) "Unmute" else "Mute", actionPendingIntent(context, ACTION_TOGGLE_MUTE, 3))
                    .addAction(0, if (state.isSpeaker) "Earpiece" else "Speaker", actionPendingIntent(context, ACTION_TOGGLE_SPEAKER, 4))
                    .addAction(0, "Hang Up", actionPendingIntent(context, ACTION_HANGUP, 5))
            }
            runCatching { nm.notify(targetId, fallback.build()) }
                .onFailure { Log.e(TAG, "Fallback call notification also failed", it) }
        }
    }

    fun cancelCallNotification(context: Context) {
        runCatching {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            nm.cancel(NOTIF_ID_INCOMING)
            nm.cancel(NOTIF_ID_ONGOING)
        }
    }

    fun showMissedCallNotification(context: Context, callerName: String, number: String) {
        val prefs = context.getSharedPreferences("asmodeus_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("missed_call_notif", true)) return
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val openAppPi = PendingIntent.getActivity(
            context,
            200,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val callBackPi = PendingIntent.getActivity(
            context,
            201,
            Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_MISSED)
            .setSmallIcon(R.drawable.ic_ni_dialer_mono)
            .setContentTitle("Missed call")
            .setContentText(callerName.ifBlank { number.ifBlank { "Unknown" } })
            .setContentIntent(openAppPi)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
            .addAction(0, "Call Back", callBackPi)
            .build()

        runCatching { nm.notify(NOTIF_ID_MISSED_BASE + (number.hashCode() and 0xFF), notif) }
    }
}

class CallNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            CallNotificationManager.ACTION_ANSWER -> CallStateHolder.answer()
            CallNotificationManager.ACTION_DECLINE, CallNotificationManager.ACTION_HANGUP -> CallStateHolder.disconnect()
            CallNotificationManager.ACTION_TOGGLE_MUTE -> CallStateHolder.toggleMute(context)
            CallNotificationManager.ACTION_TOGGLE_SPEAKER -> CallStateHolder.toggleSpeaker()
        }
    }
}
