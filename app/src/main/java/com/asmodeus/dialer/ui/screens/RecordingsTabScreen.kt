package com.asmodeus.dialer.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.asmodeus.dialer.data.ContactEntry
import com.asmodeus.dialer.ui.components.ButtonInButton
import com.asmodeus.dialer.ui.components.DialerHeader
import com.asmodeus.dialer.ui.components.GlassSurfaceRole
import com.asmodeus.dialer.ui.components.GlassTier
import com.asmodeus.dialer.ui.components.TactileCard
import com.asmodeus.dialer.ui.components.TactileCardVariant
import com.asmodeus.dialer.ui.components.TactileFab
import com.asmodeus.dialer.ui.components.TactileFabVariant
import com.asmodeus.dialer.ui.components.TactileListCard
import com.asmodeus.dialer.ui.components.TactileListIconButton
import com.asmodeus.dialer.ui.components.TactileSwitch
import com.asmodeus.dialer.ui.components.liquidGlass
import com.asmodeus.dialer.ui.components.tactileClickable
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalXColors
import com.jemcik.jemrec.recordings.Recording
import com.jemcik.jemrec.setup.SetupStep
import com.jemcik.jemrec.ui.MainViewModel
import com.jemcik.jemrec.ui.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 100% custom Click Tactile NI-Rec Recordings UI — zero traces of JemRec,
 * Contact Name → Date → Time → Rest display & filename ordering, and
 * full Contact Filter Rules (All Contacts, Only Selected, All Except, Unknown Callers).
 */
@Composable
fun RecordingsTabScreen(
    contacts: List<ContactEntry>,
    recFilterMode: String,
    recUnknownCallers: Boolean,
    recSelectedNumbers: Set<String>,
    onRecFilterModeChange: (String) -> Unit,
    onRecUnknownCallersToggle: (Boolean) -> Unit,
    onToggleRecSelectedNumber: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAppSettings: () -> Unit,
    showRecorderSettings: Boolean,
    onShowRecorderSettingsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    vm: MainViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    var searchQuery by remember { mutableStateOf("") }

    LifecycleResumeEffect(Unit) {
        vm.refreshSetup()
        vm.alertSeen()
        vm.screenResumed(true)
        onPauseOrDispose { vm.screenResumed(false) }
    }

    LaunchedEffect(Unit) {
        vm.refresh()
    }

    val filtered = remember(state.recordings, searchQuery) {
        if (searchQuery.isBlank()) {
            state.recordings
        } else {
            val q = searchQuery.trim().lowercase()
            state.recordings.filter {
                it.name.lowercase().contains(q) ||
                    (it.caller?.lowercase()?.contains(q) == true) ||
                    (it.number?.lowercase()?.contains(q) == true) ||
                    it.whenLabel.lowercase().contains(q)
            }
        }
    }

    val headerHazeState = rememberHazeState()
    Box(modifier = modifier.fillMaxSize()) {
        if (showRecorderSettings) {
            RecorderSettingsSubView(
                state = state,
                vm = vm,
                contacts = contacts,
                recFilterMode = recFilterMode,
                recUnknownCallers = recUnknownCallers,
                recSelectedNumbers = recSelectedNumbers,
                onRecFilterModeChange = onRecFilterModeChange,
                onRecUnknownCallersToggle = onRecUnknownCallersToggle,
                onToggleRecSelectedNumber = onToggleRecSelectedNumber,
                onBack = { onShowRecorderSettingsChange(false) },
            )
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(headerHazeState),
            contentPadding = PaddingValues(start = ClickTokens.Space.screenPad, end = ClickTokens.Space.screenPad, top = 112.dp, bottom = 156.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "daemon_hero") {
                DaemonStatusHeroCard(
                    state = state,
                    vm = vm,
                    onOpenRecorderSettings = { onShowRecorderSettingsChange(true) },
                )
            }

            if (state.recordings.isNotEmpty() || searchQuery.isNotEmpty()) {
                item(key = "rec_search") {
                    TactileCard(
                        variant = TactileCardVariant.Recessed,
                        cornerRadius = ClickTokens.Radius.pill,
                        contentPadding = 11.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text("Search ${state.recordings.size} recordings...", fontFamily = font, color = colors.textSecondary, fontSize = 13.5.sp)
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = {
                                        searchQuery = it
                                        vm.setQuery(it)
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(fontFamily = font, color = colors.textPrimary, fontSize = 13.5.sp),
                                    cursorBrush = SolidColor(colors.accent),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .tactileClickable {
                                            searchQuery = ""
                                            vm.setQuery("")
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty_recs") {
                    TactileCard(variant = TactileCardVariant.Recessed, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.accent, modifier = Modifier.size(28.dp))
                            Text(
                                text = if (state.step == SetupStep.READY) "No recordings yet" else "Complete setup above to record calls",
                                fontFamily = font,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                            )
                            Text(
                                text = "Both sides · Zero root · Zero announcement",
                                fontFamily = GeistMonoFamily,
                                color = colors.textSecondary,
                                fontSize = 10.5.sp,
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.name }, contentType = { "recording_row" }) { rec ->
                    val isThisPlaying = state.playingName == rec.name
                    RecordingTactileRow(
                        rec = rec,
                        isPlaying = isThisPlaying && state.playing,
                        isCurrent = isThisPlaying,
                        progressFraction = if (isThisPlaying && state.durationMs > 0) {
                            (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f,
                        onPlayPause = { vm.play(rec) },
                        onToggleKeep = { vm.toggleKept(rec) },
                        onShare = { vm.shareOriginal(rec) },
                    )
                }
            }
        }

        DialerHeader(
            title = "NI-Rec",
            onToggleTheme = onToggleTheme,
            onOpenSettings = onOpenAppSettings,
            blurSourceState = headerHazeState,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun DaemonStatusHeroCard(
    state: UiState,
    vm: MainViewModel,
    onOpenRecorderSettings: () -> Unit,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val context = LocalContext.current

    val isReady = state.step == SetupStep.READY && state.daemonRunning
    val statusTitle = when {
        isReady -> "NI-Rec Engine Active"
        state.step == SetupStep.READY -> "NI-Rec Paused"
        state.step == SetupStep.NEEDS_PERMISSIONS -> "Grant NI-Rec Permissions"
        state.step == SetupStep.NEEDS_DEBUGGING_CHOICE -> "USB & Wireless Debugging"
        state.step == SetupStep.NEEDS_KEEP_PAIRED_CHOICE -> "Keep Pairing Active"
        state.step == SetupStep.NEEDS_BACKGROUND_CHOICE -> "Allow Background Run"
        state.step == SetupStep.NEEDS_PAIRING -> "Pair Wireless Debugging"
        state.step == SetupStep.NEEDS_DEVELOPER_OPTIONS -> "Enable Developer Options"
        state.step == SetupStep.NEEDS_CONNECTION -> "Finish Connecting"
        state.step == SetupStep.FINISHING -> "Starting NI-Rec Engine..."
        else -> "Setup NI-Rec Recorder"
    }
    val statusSub = when {
        isReady -> "BOTH SIDES · AUTO-RECORD · ${state.recordings.size} CALLS"
        state.step == SetupStep.READY -> "TAP RESUME TO ACTIVATE CALL RECORDING"
        state.step == SetupStep.NEEDS_PERMISSIONS -> "NOTIFICATIONS & AUDIO NEEDED FOR NI-REC"
        state.step == SetupStep.NEEDS_DEBUGGING_CHOICE -> "KEEP ADB DEBUGGING VISIBLE FOR LOOPBACK"
        state.step == SetupStep.NEEDS_KEEP_PAIRED_CHOICE -> "PREVENT 7-DAY WIRELESS PAIRING TIMEOUT"
        state.step == SetupStep.NEEDS_BACKGROUND_CHOICE -> "LET NI-REC SURVIVE SCREEN-OFF"
        state.step == SetupStep.NEEDS_PAIRING -> "ONE-TIME 6-DIGIT LOOPBACK PAIRING · NO ROOT"
        state.step == SetupStep.NEEDS_DEVELOPER_OPTIONS -> "ENABLE USB + WIRELESS DEBUGGING IN SETTINGS"
        state.step == SetupStep.NEEDS_CONNECTION -> "TURN ON WIRELESS DEBUGGING & RECONNECT"
        state.step == SetupStep.FINISHING -> "GRANTING CAPTURE & STARTING ENGINE"
        else -> "STEP: ${state.step.name.replace('_', ' ')}"
    }

    TactileCard(variant = TactileCardVariant.Hero, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(statusTitle, fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text(statusSub, fontFamily = GeistMonoFamily, color = colors.accent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
                TactileFab(
                    onClick = onOpenRecorderSettings,
                    size = 40.dp,
                    variant = TactileFabVariant.Surface,
                    contentDescription = "NI-Rec Settings",
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                }
            }

            if (!isReady) {
                val cta: Pair<String, () -> Unit> = when (state.step) {
                    SetupStep.NEEDS_PERMISSIONS -> "Open App Permissions" to {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        vm.refreshSetup()
                    }
                    SetupStep.NEEDS_DEBUGGING_CHOICE -> "Continue NI-Rec Setup" to {
                        vm.setHideDebugNotification(false)
                        vm.refreshSetup()
                    }
                    SetupStep.NEEDS_KEEP_PAIRED_CHOICE -> "Keep Pairing & Continue" to {
                        vm.setKeepPaired(true)
                        vm.refreshSetup()
                    }
                    SetupStep.NEEDS_BACKGROUND_CHOICE -> "Continue NI-Rec Setup" to {
                        vm.confirmBackgroundChoice()
                        vm.refreshSetup()
                    }
                    SetupStep.NEEDS_DEVELOPER_OPTIONS -> "Open Developer Options" to {
                        runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        vm.confirmDeveloperOptions()
                    }
                    SetupStep.NEEDS_PAIRING -> "Start Pairing Notification" to {
                        vm.showPairingNotification()
                        runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                    SetupStep.NEEDS_CONNECTION -> "Reconnect NI-Rec Engine" to { vm.reconnect() }
                    SetupStep.FINISHING -> "Retry Starting Engine" to { vm.retryFinish() }
                    SetupStep.READY -> "Resume NI-Rec Engine" to { vm.bootstrapDaemon() }
                    SetupStep.CHECKING -> "Refresh NI-Rec Status" to { vm.refreshSetup() }
                }
                ButtonInButton(
                    text = cta.first,
                    onClick = cta.second,
                    outerColor = colors.surfaceButton,
                    discColor = colors.accent,
                    textColor = colors.textPrimary,
                    innerGlyph = { Icon(Icons.Filled.Refresh, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp)) },
                )
            }
        }
    }
}

@Composable
private fun RecordingTactileRow(
    rec: Recording,
    isPlaying: Boolean,
    isCurrent: Boolean,
    progressFraction: Float,
    onPlayPause: () -> Unit,
    onToggleKeep: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current

    // Contact Name → Date → Time → Rest ordering
    val displayTitle = rec.caller?.takeIf { it.isNotBlank() }
        ?: rec.number?.takeIf { it.isNotBlank() }
        ?: rec.name.substringBeforeLast('.')
    val dateTimeStr = remember(rec.startedAtMillis, rec.whenLabel) {
        val ms = rec.startedAtMillis
        if (ms != null && ms > 0L) {
            SimpleDateFormat("yyyy-MM-dd · HH:mm", Locale.getDefault()).format(Date(ms))
        } else {
            rec.whenLabel
        }
    }

    TactileListCard(
        cornerRadius = ClickTokens.Radius.card,
        contentPadding = 14.dp,
        onClick = onPlayPause,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TactileListIconButton(
                    onClick = onPlayPause,
                    size = 44.dp,
                    variant = if (isPlaying) TactileFabVariant.Accent else TactileFabVariant.Surface,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = if (isPlaying) colors.onAccent else colors.accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        fontFamily = font,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$dateTimeStr · ${rec.durationLabel} · ${rec.sizeLabel} · ${if (rec.incoming) "IN" else "OUT"}",
                        fontFamily = GeistMonoFamily,
                        color = colors.textSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TactileListIconButton(onClick = onToggleKeep, size = 38.dp, variant = TactileFabVariant.Surface, contentDescription = "Save / Keep") {
                    Icon(
                        imageVector = if (rec.kept) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = null,
                        tint = if (rec.kept) colors.accent else colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                TactileListIconButton(onClick = onShare, size = 38.dp, variant = TactileFabVariant.Surface, contentDescription = "Share") {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                }
            }

            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .liquidGlass(
                            shape = RoundedCornerShape(ClickTokens.Radius.pill),
                            tier = GlassTier.SPECULAR,
                            role = GlassSurfaceRole.RECESSED,
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceAtLeast(0.03f))
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(colors.accent),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecorderSettingsSubView(
    state: UiState,
    vm: MainViewModel,
    contacts: List<ContactEntry>,
    recFilterMode: String,
    recUnknownCallers: Boolean,
    recSelectedNumbers: Set<String>,
    onRecFilterModeChange: (String) -> Unit,
    onRecUnknownCallersToggle: (Boolean) -> Unit,
    onToggleRecSelectedNumber: (String) -> Unit,
    onBack: () -> Unit,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ClickTokens.Space.screenPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TactileFab(onClick = onBack, size = 40.dp, variant = TactileFabVariant.Surface, contentDescription = "Back") {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
            }
            Text("NI-Rec Settings", fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = ClickTokens.Space.screenPad, end = ClickTokens.Space.screenPad, bottom = 156.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // NI-Rec Recording Filter Rules (All Contacts / Only Selected / All Except + Unknown Callers)
            item(key = "rec_rules") {
                TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("WHO TO RECORD (NI-REC RULES)", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                "all" to "All Contacts",
                                "only_selected" to "Only Selected",
                                "except_selected" to "All Except",
                            ).forEach { (key, label) ->
                                val active = recFilterMode == key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                        .background(if (active) colors.accent else colors.surfaceButton)
                                        .border(1.dp, if (active) colors.accent else colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.pill))
                                        .tactileClickable(feedback = ClickTokens.Feedback.SNAP) { onRecFilterModeChange(key) }
                                        .padding(vertical = 9.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = font,
                                        color = if (active) colors.onAccent else colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        RecorderSwitchRow(
                            title = "Record Unknown Callers",
                            subtitle = "Automatically record numbers not saved in Contacts",
                            checked = recUnknownCallers,
                            onCheckedChange = onRecUnknownCallersToggle,
                        )
                    }
                }
            }

            // Contact Picker when "Only Selected" or "All Except" is active
            if (recFilterMode != "all") {
                item(key = "rec_contact_picker_hdr") {
                    Text(
                        text = if (recFilterMode == "only_selected") "ONLY RECORD THESE CONTACTS (${recSelectedNumbers.size})" else "EXCLUDE THESE CONTACTS (${recSelectedNumbers.size})",
                        fontFamily = GeistMonoFamily,
                        color = colors.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
                items(contacts.take(60), key = { "rec_pick_${it.id}" }) { c ->
                    val primaryNum = c.numbers.firstOrNull().orEmpty()
                    val norm = primaryNum.filter(Char::isDigit).takeLast(9)
                    val checked = norm.isNotEmpty() && norm in recSelectedNumbers
                    TactileListCard(
                        cornerRadius = ClickTokens.Radius.compact,
                        contentPadding = 12.dp,
                        onClick = { if (primaryNum.isNotBlank()) onToggleRecSelectedNumber(primaryNum) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(primaryNum, fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.5.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (checked) colors.accent else colors.surfaceButton)
                                    .border(1.dp, if (checked) colors.accent else colors.surfaceButtonBorder, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (checked) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }

            item(key = "capture_engine") {
                TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("NI-REC CAPTURE ENGINE", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                        RecorderSwitchRow("Auto-Record Calls", "Record incoming & outgoing calls automatically", state.automatic) {
                            vm.setAutomatic(it)
                        }
                        RecorderSwitchRow("In-Call Floating Button", "Show quick record trigger over calls", state.callButton) {
                            vm.setCallButton(it)
                        }
                        RecorderSwitchRow("After-Call Notification", "Notify when a call recording is saved", state.afterCallNotice) {
                            vm.setAfterCallNotice(it)
                        }
                        RecorderSwitchRow("Both Sides in Both Ears", "Mix uplink & downlink into both stereo channels", state.bothEars) {
                            vm.setBothEars(it)
                        }
                        RecorderSwitchRow("Mono Call Audio", "Save smaller mono call recordings", state.monoCalls) {
                            vm.setMonoCalls(it)
                        }
                        RecorderSwitchRow("Exact Call Tracking", "Match recordings cleanly with Telecom call state", state.callTracking) {
                            vm.setCallTracking(it)
                        }
                    }
                }
            }

            item(key = "maintenance") {
                TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("MAINTENANCE & PAIRING", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                        val ctx = LocalContext.current
                        ButtonInButton(
                            text = "Re-Pair Wireless Debugging",
                            onClick = {
                                // Show pairing notification synchronously FIRST so it can never be dropped
                                vm.showPairingNotification()
                                vm.pairAgain()
                                runCatching {
                                    ctx.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                                onBack()
                            },
                            outerColor = colors.surfaceButton,
                            discColor = colors.accent,
                            textColor = colors.textPrimary,
                            innerGlyph = { Icon(Icons.Filled.Refresh, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp)) },
                        )
                        if (state.trashed.isNotEmpty()) {
                            ButtonInButton(
                                text = "Restore ${state.trashed.size} Trashed Recording(s)",
                                onClick = { vm.restoreAll() },
                                outerColor = colors.surfaceButton,
                                discColor = colors.accent,
                                textColor = colors.textPrimary,
                                innerGlyph = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecorderSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, fontFamily = font, color = colors.textSecondary, fontSize = 11.5.sp)
        }
        TactileSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
