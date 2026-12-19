package com.asmodeus.dialer

import android.content.Intent
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.SwapCalls
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asmodeus.dialer.data.CallNote
import com.asmodeus.dialer.data.CallNotesStore
import com.asmodeus.dialer.data.DialerRepository
import com.asmodeus.dialer.telephony.ActiveCallUiState
import com.asmodeus.dialer.telephony.CallBubbleService
import com.asmodeus.dialer.telephony.CallStateHolder
import com.asmodeus.dialer.ui.components.ContactAvatar
import com.asmodeus.dialer.ui.components.DotMatrixTimer
import com.asmodeus.dialer.ui.components.TactileCard
import com.asmodeus.dialer.ui.components.TactileCardVariant
import com.asmodeus.dialer.ui.components.TactileFab
import com.asmodeus.dialer.ui.components.TactileFabVariant
import com.asmodeus.dialer.ui.components.tactileClickable
import com.asmodeus.dialer.ui.screens.CallNoteEditorDialog
import com.asmodeus.dialer.ui.theme.AsmodeusTheme
import com.asmodeus.dialer.ui.theme.ClickFx
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalDialpadTonesEnabled
import com.asmodeus.dialer.ui.theme.LocalXColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val IN_CALL_DTMF_ROWS = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("*", "0", "#"),
)

private val QUICK_REJECT_REPLIES = listOf(
    "I'll call you right back",
    "In a meeting",
    "Can't talk now",
)

class CallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = DialerRepository(this)
        setContent {
            AsmodeusTheme(
                themeMode = repo.getThemeMode(),
                accentHex = repo.getAccentHex(),
                monetEnabled = repo.isMonetEnabled(),
                fontMode = repo.getFontMode(),
                customFontPath = repo.getCustomFontPath(),
                fontScaleMultiplier = repo.getFontScale(),
                vibrationStrength = repo.getVibrationStrength(),
                soundsEnabled = repo.isSoundsEnabled(),
                dialpadTonesEnabled = repo.isDialpadTonesEnabled(),
            ) {
                val callState by CallStateHolder.state.collectAsStateWithLifecycle()
                LaunchedEffect(callState.hasCall) {
                    if (!callState.hasCall) finish()
                }
                FullInCallScreen(
                    callState = callState,
                    onAddCall = {
                        // Launch NI-Dialer directly to Dialpad for placing a 2nd call!
                        startActivity(
                            Intent(this@CallActivity, MainActivity::class.java)
                                .putExtra("open_dialpad", true)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        )
                    },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        CallBubbleService.hide(this)
    }

    override fun onStop() {
        super.onStop()
        if (CallStateHolder.state.value.hasCall && !isFinishing) {
            CallBubbleService.show(this)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullInCallScreen(
    callState: ActiveCallUiState,
    onAddCall: () -> Unit,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dtmfOn = LocalDialpadTonesEnabled.current
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var showKeypad by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteSavedBanner by remember { mutableStateOf(false) }
    var dtmfEntered by remember { mutableStateOf("") }

    BackHandler(enabled = showKeypad) {
        showKeypad = false
    }

    LaunchedEffect(callState.state, callState.connectTimeMillis) {
        while (callState.state == Call.STATE_ACTIVE && callState.connectTimeMillis > 0L) {
            elapsedSec = ((System.currentTimeMillis() - callState.connectTimeMillis) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val callerTitle = callState.callerName.ifBlank { callState.number.ifBlank { "Unknown" } }
    val timerStr = "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60)
    val stateLabel = when (callState.state) {
        Call.STATE_RINGING -> "INCOMING CALL"
        Call.STATE_DIALING, Call.STATE_CONNECTING -> "DIALING..."
        Call.STATE_HOLDING -> "ON HOLD"
        Call.STATE_ACTIVE -> "ACTIVE · HD VOICE"
        else -> "ENDED"
    }

    val hasBluetooth = (callState.supportedAudioRoutes and CallAudioState.ROUTE_BLUETOOTH) != 0
    val audioIcon = when (callState.audioRoute) {
        CallAudioState.ROUTE_SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp
        CallAudioState.ROUTE_BLUETOOTH -> Icons.Filled.BluetoothAudio
        else -> Icons.Filled.Hearing
    }
    val audioLabel = when (callState.audioRoute) {
        CallAudioState.ROUTE_SPEAKER -> "SPEAKER"
        CallAudioState.ROUTE_BLUETOOTH -> "BLUETOOTH"
        else -> "EARPIECE"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.accent.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                        colors.background,
                        colors.background,
                    )
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Redesigned Top Bar: Bigger, cleaner, generously padded NI-Rec & Add Note controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                        .background(if (callState.isRecording) colors.dangerRedSoft else colors.accentSoft)
                        .border(
                            1.dp,
                            if (callState.isRecording) colors.dangerRed.copy(alpha = 0.45f) else colors.accent.copy(alpha = 0.35f),
                            RoundedCornerShape(ClickTokens.Radius.pill),
                        )
                        .tactileClickable { CallStateHolder.toggleRecording(context) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (callState.isRecording) Icons.Filled.FiberManualRecord else Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = if (callState.isRecording) colors.dangerRed else colors.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (callState.isRecording) "REC · LIVE" else "NI-REC",
                        fontFamily = GeistMonoFamily,
                        color = if (callState.isRecording) colors.dangerRed else colors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                        .background(if (noteSavedBanner) colors.accentSoft else colors.surfaceButton)
                        .border(
                            1.dp,
                            if (noteSavedBanner) colors.accent.copy(alpha = 0.45f) else colors.surfaceButtonBorder,
                            RoundedCornerShape(ClickTokens.Radius.pill),
                        )
                        .tactileClickable { showNoteDialog = true }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Filled.EditNote, contentDescription = "Add Call Note", tint = colors.accent, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (noteSavedBanner) "SAVED" else "ADD NOTE",
                        fontFamily = GeistMonoFamily,
                        color = if (noteSavedBanner) colors.accent else colors.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            if (callState.hasSecondaryCall) {
                Spacer(Modifier.height(10.dp))
                TactileCard(
                    variant = TactileCardVariant.Recessed,
                    cornerRadius = ClickTokens.Radius.pill,
                    contentPadding = 10.dp,
                    onClick = { CallStateHolder.swapCalls() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.SwapCalls, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "On Hold: ${callState.secondaryCallerName}",
                            fontFamily = font,
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text("SWAP", fontFamily = GeistMonoFamily, color = colors.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            ContactAvatar(
                name = callerTitle,
                photoUri = callState.callerPhotoUri,
                size = 148.dp,
                fontSize = 48.sp,
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = callerTitle,
                fontFamily = font,
                color = colors.textPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (callState.number.isNotBlank() && callState.number != callerTitle) {
                Spacer(Modifier.height(3.dp))
                Text(callState.number, fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 12.5.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(stateLabel, fontFamily = GeistMonoFamily, color = colors.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)

            if (callState.state == Call.STATE_ACTIVE) {
                Spacer(Modifier.height(18.dp))
                DotMatrixTimer(
                    text = timerStr,
                    activeColor = colors.accent,
                    inactiveColor = colors.textPrimary.copy(alpha = 0.08f),
                    dotSize = 4.5.dp,
                    dotGap = 2.dp,
                )
            }

            Spacer(Modifier.weight(1f))

            if (callState.state == Call.STATE_RINGING) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp),
                ) {
                    QUICK_REJECT_REPLIES.forEach { reply ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                .background(colors.surfaceButton)
                                .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.pill))
                                .tactileClickable { CallStateHolder.rejectWithMessage(reply) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(reply, fontFamily = font, color = colors.textPrimary, fontSize = 11.5.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    TactileFab(onClick = { CallStateHolder.disconnect() }, size = 72.dp, variant = TactileFabVariant.Danger, contentDescription = "Decline") {
                        Icon(Icons.Filled.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    TactileFab(onClick = { CallStateHolder.answer() }, size = 72.dp, variant = TactileFabVariant.Accent, contentDescription = "Answer") {
                        Icon(Icons.Filled.Call, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(30.dp))
                    }
                }
            } else {
                // 2x3 Click Tactile Control Grid
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        InCallControlTile(
                            label = if (callState.isMuted) "UNMUTE" else "MUTE",
                            icon = if (callState.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            active = callState.isMuted,
                            onClick = { CallStateHolder.toggleMute(context) },
                            modifier = Modifier.weight(1f),
                        )
                        InCallControlTile(
                            label = "KEYPAD",
                            icon = Icons.Filled.Dialpad,
                            active = showKeypad,
                            onClick = { showKeypad = !showKeypad },
                            modifier = Modifier.weight(1f),
                        )
                        InCallControlTile(
                            label = audioLabel,
                            icon = audioIcon,
                            active = callState.audioRoute != CallAudioState.ROUTE_EARPIECE,
                            onClick = {
                                val nextRoute = when (callState.audioRoute) {
                                    CallAudioState.ROUTE_EARPIECE -> CallAudioState.ROUTE_SPEAKER
                                    CallAudioState.ROUTE_SPEAKER -> if (hasBluetooth) CallAudioState.ROUTE_BLUETOOTH else CallAudioState.ROUTE_EARPIECE
                                    else -> CallAudioState.ROUTE_EARPIECE
                                }
                                CallStateHolder.setAudioRoute(nextRoute)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        InCallControlTile(
                            label = if (callState.isHeld) "RESUME" else "HOLD",
                            icon = Icons.Filled.Pause,
                            active = callState.isHeld,
                            enabled = callState.canHold,
                            onClick = { CallStateHolder.toggleHold() },
                            modifier = Modifier.weight(1f),
                        )
                        InCallControlTile(
                            label = if (callState.isRecording) "STOP REC" else "RECORD",
                            icon = if (callState.isRecording) Icons.Filled.FiberManualRecord else Icons.Filled.GraphicEq,
                            active = callState.isRecording,
                            onClick = { CallStateHolder.toggleRecording(context) },
                            modifier = Modifier.weight(1f),
                        )
                        InCallControlTile(
                            label = "ADD CALL",
                            icon = Icons.Filled.AddIcCall,
                            active = false,
                            onClick = onAddCall,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                TactileFab(onClick = { CallStateHolder.disconnect() }, size = 68.dp, variant = TactileFabVariant.Danger, contentDescription = "End Call") {
                    Icon(Icons.Filled.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        // Tap-outside scrim to dismiss In-Call Keypad
        if (showKeypad && callState.state != Call.STATE_RINGING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showKeypad = false },
            )
        }

        // In-Call DTMF Keypad — exact same rounded margined floating card style as Recent Dialpad!
        AnimatedVisibility(
            visible = showKeypad && callState.state != Call.STATE_RINGING,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            val sheetShape = RoundedCornerShape(ClickTokens.Radius.hero)
            val shadowSpot = Color.Black.copy(alpha = if (colors.isDark) 0.60f else 0.20f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .shadow(16.dp, sheetShape, clip = false, ambientColor = shadowSpot, spotColor = shadowSpot)
                    .clip(sheetShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, Brush.verticalGradient(listOf(colors.glassRimTop, colors.glassRimSide)), sheetShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = dtmfEntered.ifEmpty { "IN-CALL KEYPAD" },
                        fontFamily = GeistMonoFamily,
                        color = if (dtmfEntered.isEmpty()) colors.textSecondary else colors.accent,
                        fontSize = if (dtmfEntered.isEmpty()) 11.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TactileFab(onClick = { showKeypad = false }, size = 38.dp, variant = TactileFabVariant.Surface, contentDescription = "Hide Keypad") {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    }
                }

                IN_CALL_DTMF_ROWS.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { digit ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(ClickTokens.Radius.compact))
                                    .background(colors.surfaceButton)
                                    .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.compact))
                                    .tactileClickable(feedback = ClickTokens.Feedback.TICK) {
                                        ClickFx.playDtmf(digit, dtmfOn)
                                        CallStateHolder.playDtmf(digit.first())
                                        dtmfEntered += digit
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(digit, fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                TactileFab(onClick = { CallStateHolder.disconnect() }, size = 60.dp, variant = TactileFabVariant.Danger, contentDescription = "End Call") {
                    Icon(Icons.Filled.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }
        }

        if (showNoteDialog) {
            val callDirLabel = when (callState.state) {
                Call.STATE_RINGING -> "INCOMING"
                Call.STATE_DIALING, Call.STATE_CONNECTING -> "OUTGOING"
                else -> "CALL"
            }
            val startAt = if (callState.connectTimeMillis > 0L) callState.connectTimeMillis else callState.startedAtFallbackMillis
            CallNoteEditorDialog(
                initial = CallNote(
                    contactName = callerTitle,
                    number = callState.number,
                    callDurationSec = elapsedSec,
                    callStartedAtMillis = startAt,
                    takenAtMillis = System.currentTimeMillis(),
                    noteText = "",
                    callDirection = callDirLabel,
                    simSlotLabel = "SIM 1",
                    wasRecording = callState.isRecording,
                    audioRouteLabel = audioLabel,
                    photoUri = callState.callerPhotoUri,
                ),
                onDismiss = { showNoteDialog = false },
                onSave = { saved ->
                    scope.launch {
                        CallNotesStore.upsert(
                            context,
                            saved.copy(
                                callDurationSec = elapsedSec,
                                callStartedAtMillis = startAt,
                                takenAtMillis = System.currentTimeMillis(),
                                wasRecording = callState.isRecording,
                                audioRouteLabel = audioLabel,
                            ),
                        )
                        noteSavedBanner = true
                        delay(2500L)
                        noteSavedBanner = false
                    }
                    showNoteDialog = false
                },
            )
        }
    }
}

@Composable
private fun InCallControlTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LocalXColors.current
    TactileCard(
        variant = TactileCardVariant.Standard,
        cornerRadius = ClickTokens.Radius.card,
        backgroundColor = if (active) colors.accentSoft else colors.surfaceButton,
        contentPadding = 10.dp,
        onClick = if (enabled) onClick else null,
        modifier = modifier
            .height(80.dp)
            .alpha(if (enabled) 1f else 0.45f),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) colors.accent else colors.textPrimary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                fontFamily = GeistMonoFamily,
                color = if (active) colors.accent else colors.textSecondary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}
