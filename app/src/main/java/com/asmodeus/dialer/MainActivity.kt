package com.asmodeus.dialer

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asmodeus.dialer.telephony.CallNotificationManager
import com.asmodeus.dialer.ui.components.DialerTab
import com.asmodeus.dialer.ui.components.DialpadSheet
import com.asmodeus.dialer.ui.components.FloatingPillNavBar
import com.asmodeus.dialer.ui.components.LiquidGlassBackdrop
import com.asmodeus.dialer.ui.components.LocalAppHazeState
import com.asmodeus.dialer.ui.components.MmiUssdDialog
import com.asmodeus.dialer.ui.components.isMmiOrUssdCode
import com.asmodeus.dialer.ui.screens.CallNotesScreen
import com.asmodeus.dialer.ui.screens.ContactDetailScreen
import com.asmodeus.dialer.ui.screens.ContactEditorScreen
import com.asmodeus.dialer.ui.screens.ContactsScreen
import com.asmodeus.dialer.ui.screens.PermissionCenterScreen
import com.asmodeus.dialer.ui.screens.PermissionStatusSummary
import com.asmodeus.dialer.ui.screens.RecentsScreen
import com.asmodeus.dialer.ui.screens.RecordingsTabScreen
import com.asmodeus.dialer.ui.screens.SettingsScreen
import com.asmodeus.dialer.ui.screens.inspectPermissionSummary
import com.asmodeus.dialer.ui.theme.AsmodeusTheme
import com.asmodeus.dialer.ui.theme.ClickFx
import com.asmodeus.dialer.viewmodel.DialerViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: DialerViewModel by viewModels()
    private val permissionTick = mutableIntStateOf(0)
    private val requestedTab = mutableStateOf<DialerTab?>(null)
    private val openDialpadTrigger = mutableIntStateOf(0)

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionTick.intValue++
        viewModel.refreshAll(force = true)
        requestDefaultDialerRoleIfUnset()
    }

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        permissionTick.intValue++
        viewModel.refreshAll(force = true)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CallNotificationManager.ensureChannels(this)
        handleIncomingIntent(intent)
        // Only launch runtime permission dialog if any core permission is actually missing (<200ms cold start!)
        requestMissingRuntimePermissionsOnly()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val permTick = permissionTick.intValue
            val permSummary = remember(permTick) { inspectPermissionSummary(this@MainActivity) }

            AsmodeusTheme(
                themeMode = state.themeMode,
                accentHex = state.accentHex,
                monetEnabled = state.monetEnabled,
                fontMode = state.fontMode,
                customFontPath = state.customFontPath,
                fontScaleMultiplier = state.fontScale,
                vibrationStrength = state.vibrationStrength,
                soundsEnabled = state.soundsEnabled,
                dialpadTonesEnabled = state.dialpadTonesEnabled,
                liquidGlassMode = state.liquidGlassMode,
            ) {
                AsmodeusDialerRoot(
                    viewModel = viewModel,
                    permissionSummary = permSummary,
                    initialTab = requestedTab.value,
                    openDialpadTrigger = openDialpadTrigger.intValue,
                    onConsumedInitialTab = { requestedTab.value = null },
                    onRequestAllAndDefault = {
                        requestAllRuntimePermissions()
                        requestDefaultDialerRole()
                    },
                    onRequestDefaultDialer = { requestDefaultDialerRole() },
                    onRequestPermissions = { perms -> permissionsLauncher.launch(perms) },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        permissionTick.intValue++
        viewModel.refreshAll(force = false)
    }

    override fun onStop() {
        ClickFx.releaseDtmf()
        super.onStop()
    }

    override fun onDestroy() {
        ClickFx.releaseDtmf()
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val compName = intent.component?.className.orEmpty()
        if (compName.endsWith("ContactsLauncherAlias") || intent.type?.startsWith("vnd.android.cursor.dir/") == true) {
            requestedTab.value = DialerTab.CONTACTS
        } else if (intent.getStringExtra("open_tab") == "recordings") {
            requestedTab.value = DialerTab.RECORDINGS
        }
        if (intent.getBooleanExtra("open_dialpad", false)) {
            openDialpadTrigger.intValue++
        }
        val data = intent.data ?: return
        if (data.scheme == "tel") {
            val num = data.schemeSpecificPart.orEmpty()
            if (num.isNotBlank()) viewModel.setDialpadDigits(num)
        }
    }

    private fun requestDefaultDialerRoleIfUnset() {
        val rm = getSystemService(RoleManager::class.java) ?: return
        if (rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
            runCatching { roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER)) }
        }
    }

    private fun requestDefaultDialerRole() {
        val rm = getSystemService(RoleManager::class.java) ?: return
        if (rm.isRoleAvailable(RoleManager.ROLE_DIALER)) {
            runCatching { roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER)) }
        }
    }

    private fun allCorePermissions(): List<String> = buildList {
        add(Manifest.permission.READ_CALL_LOG)
        add(Manifest.permission.WRITE_CALL_LOG)
        add(Manifest.permission.READ_CONTACTS)
        add(Manifest.permission.WRITE_CONTACTS)
        add(Manifest.permission.GET_ACCOUNTS)
        add(Manifest.permission.CALL_PHONE)
        add(Manifest.permission.READ_PHONE_STATE)
        add(Manifest.permission.READ_PHONE_NUMBERS)
        add(Manifest.permission.ANSWER_PHONE_CALLS)
        add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestMissingRuntimePermissionsOnly() {
        val missing = allCorePermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionsLauncher.launch(missing.toTypedArray())
        }
    }

    private fun requestAllRuntimePermissions() {
        val missing = allCorePermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            val anyCanAsk = missing.any { shouldShowRequestPermissionRationale(it) }
            if (!anyCanAsk && permissionTick.intValue > 1) {
                // Handle "Don't ask again" permanently denied state cleanly by opening App Settings
                runCatching {
                    startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            } else {
                permissionsLauncher.launch(missing.toTypedArray())
            }
        }
    }
}

@Composable
private fun AsmodeusDialerRoot(
    viewModel: DialerViewModel,
    permissionSummary: PermissionStatusSummary,
    initialTab: DialerTab?,
    openDialpadTrigger: Int,
    onConsumedInitialTab: () -> Unit,
    onRequestAllAndDefault: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: (Array<String>) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val startPage = initialTab?.ordinal ?: 0
    val pagerState = rememberPagerState(initialPage = startPage, pageCount = { DialerTab.entries.size })
    val hazeState = rememberHazeState()
    val scope = rememberCoroutineScope()

    var showDialpad by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showPermissionCenter by rememberSaveable { mutableStateOf(false) }
    var showRecorderSettings by rememberSaveable { mutableStateOf(false) }
    var newNoteTrigger by remember { mutableIntStateOf(0) }
    var activeMmiCode by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialTab) {
        if (initialTab != null) {
            pagerState.scrollToPage(initialTab.ordinal)
            onConsumedInitialTab()
        }
    }

    LaunchedEffect(openDialpadTrigger) {
        if (openDialpadTrigger > 0) {
            showSettings = false
            showPermissionCenter = false
            showRecorderSettings = false
            viewModel.openContact(null)
            viewModel.closeContactEditor()
            showDialpad = true
        }
    }

    LaunchedEffect(state.dialpadDigits) {
        if (state.dialpadDigits.isNotEmpty() && !showDialpad) {
            showDialpad = true
        }
    }

    val canGoBack = showDialpad ||
        showPermissionCenter ||
        state.editingContact != null ||
        showSettings ||
        state.selectedContact != null ||
        showRecorderSettings ||
        pagerState.currentPage != 0

    BackHandler(enabled = canGoBack) {
        when {
            showDialpad -> {
                showDialpad = false
                viewModel.clearDigits()
            }
            showPermissionCenter -> showPermissionCenter = false
            state.editingContact != null -> viewModel.closeContactEditor()
            showSettings -> showSettings = false
            state.selectedContact != null -> viewModel.openContact(null)
            showRecorderSettings -> showRecorderSettings = false
            pagerState.currentPage != 0 -> scope.launch { pagerState.animateScrollToPage(0) }
        }
    }

    CompositionLocalProvider(LocalAppHazeState provides hazeState) {
    LiquidGlassBackdrop(modifier = Modifier.fillMaxSize()) {
        when {
            showPermissionCenter -> PermissionCenterScreen(
                summary = permissionSummary,
                onRequestAllAndDefault = onRequestAllAndDefault,
                onRequestDefaultDialer = onRequestDefaultDialer,
                onRequestPermissions = onRequestPermissions,
                onBack = { showPermissionCenter = false },
            )
            state.editingContact != null -> ContactEditorScreen(
                initial = state.editingContact!!,
                accounts = state.accounts,
                onSave = viewModel::saveContact,
                onDelete = viewModel::deleteContact,
                onBack = viewModel::closeContactEditor,
            )
            showSettings -> SettingsScreen(
                themeMode = state.themeMode,
                accentHex = state.accentHex,
                monetEnabled = state.monetEnabled,
                fontMode = state.fontMode,
                customFontName = state.customFontName,
                fontScale = state.fontScale,
                showNavLabels = state.showNavLabels,
                liquidGlassMode = state.liquidGlassMode,
                vibrationStrength = state.vibrationStrength,
                soundsEnabled = state.soundsEnabled,
                dialpadTonesEnabled = state.dialpadTonesEnabled,
                missedCallNotifEnabled = state.missedCallNotifEnabled,
                ongoingCallNotifEnabled = state.ongoingCallNotifEnabled,
                permissionSummary = permissionSummary,
                googleAccounts = state.accounts,
                syncStatusMessage = state.syncStatusMessage,
                blockedCount = state.blockedNumbers.size,
                featureFlags = state.featureFlags,
                onUpdateFeatureFlags = viewModel::updateFeatureFlags,
                onThemeChange = viewModel::setThemeMode,
                onAccentHexChange = viewModel::setAccentHex,
                onMonetToggle = viewModel::setMonetEnabled,
                onFontModeChange = viewModel::setFontMode,
                onImportFont = viewModel::importCustomFont,
                onFontScaleChange = viewModel::setFontScale,
                onShowNavLabelsToggle = viewModel::setShowNavLabels,
                onLiquidGlassModeChange = viewModel::setLiquidGlassMode,
                onVibrationStrengthChange = viewModel::setVibrationStrength,
                onSoundsToggle = viewModel::setSoundsEnabled,
                onDialpadTonesToggle = viewModel::setDialpadTonesEnabled,
                onMissedCallNotifToggle = viewModel::setMissedCallNotifEnabled,
                onOngoingCallNotifToggle = viewModel::setOngoingCallNotifEnabled,
                onOpenPermissionCenter = { showPermissionCenter = true },
                onSyncGoogleContacts = viewModel::syncGoogleContacts,
                onOpenRecordings = {
                    showSettings = false
                    scope.launch { pagerState.animateScrollToPage(DialerTab.RECORDINGS.ordinal) }
                },
                onBack = { showSettings = false },
            )
            state.selectedContact != null -> {
                val c = state.selectedContact!!
                val primaryNum = c.numbers.firstOrNull().orEmpty()
                val isBlocked = state.blockedNumbers.any {
                    it.filter(Char::isDigit) == primaryNum.filter(Char::isDigit) && primaryNum.isNotBlank()
                }
                ContactDetailScreen(
                    contact = c,
                    channels = state.selectedContactChannels,
                    recentLogs = state.selectedContactLogs,
                    isBlocked = isBlocked,
                    simCount = state.simCount,
                    activeSimIndex = state.activeSimIndex,
                    onToggleSim = viewModel::toggleActiveSim,
                    onBack = { viewModel.openContact(null) },
                    onCall = viewModel::placeCall,
                    onSendSms = viewModel::sendSms,
                    onWhatsAppVoice = viewModel::openWhatsAppVoice,
                    onWhatsAppVideo = viewModel::openWhatsAppVideo,
                    onWhatsAppChat = viewModel::openWhatsAppChat,
                    onToggleFavorite = { viewModel.toggleFavorite(c) },
                    onEdit = { viewModel.openEditContact(c) },
                    onShare = { viewModel.shareContact(c) },
                    onToggleBlock = viewModel::toggleBlock,
                )
            }
            else -> {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    key = { DialerTab.entries[it].name },
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(hazeState),
                    userScrollEnabled = !showRecorderSettings,
                ) { page ->
                    when (DialerTab.entries[page]) {
                        DialerTab.RECENTS -> RecentsScreen(
                            logs = state.filteredLogs,
                            filter = state.recentsFilter,
                            simCount = state.simCount,
                            showSetupBanner = permissionSummary.missingCoreCount > 0,
                            missingPermissionsCount = permissionSummary.missingCoreCount,
                            onOpenPermissionCenter = { showPermissionCenter = true },
                            onSelectFilter = viewModel::setRecentsFilter,
                            onCall = { num, sim -> viewModel.placeCall(num, sim) },
                            onOpenContactInfo = viewModel::openContactByNumber,
                            onToggleTheme = viewModel::toggleDarkLight,
                            onOpenSettings = { showSettings = true },
                        )
                        DialerTab.CONTACTS -> ContactsScreen(
                            contacts = state.filteredContacts,
                            favorites = state.favorites,
                            query = state.contactQuery,
                            simCount = state.simCount,
                            syncStatusMessage = state.syncStatusMessage,
                            fastAlphaScrollerEnabled = state.featureFlags.fastAlphaScroller,
                            onQueryChange = viewModel::setContactQuery,
                            onSelectContact = viewModel::openContact,
                            onCall = { num, sim -> viewModel.placeCall(num, sim) },
                            onSyncGoogle = viewModel::syncGoogleContacts,
                            onToggleTheme = viewModel::toggleDarkLight,
                            onOpenSettings = { showSettings = true },
                        )
                        DialerTab.RECORDINGS -> RecordingsTabScreen(
                            contacts = state.contacts,
                            recFilterMode = state.recFilterMode,
                            recUnknownCallers = state.recUnknownCallers,
                            recSelectedNumbers = state.recSelectedNumbers,
                            onRecFilterModeChange = viewModel::setRecFilterMode,
                            onRecUnknownCallersToggle = viewModel::setRecUnknownCallers,
                            onToggleRecSelectedNumber = viewModel::toggleRecSelectedNumber,
                            onToggleTheme = viewModel::toggleDarkLight,
                            onOpenAppSettings = { showSettings = true },
                            showRecorderSettings = showRecorderSettings,
                            onShowRecorderSettingsChange = { showRecorderSettings = it },
                        )
                        DialerTab.NOTES -> CallNotesScreen(
                            onToggleTheme = viewModel::toggleDarkLight,
                            onOpenSettings = { showSettings = true },
                            simCount = state.simCount,
                            onCall = { num, sim -> viewModel.placeCall(num, sim) },
                            isCurrentTab = pagerState.currentPage == DialerTab.NOTES.ordinal,
                            openNewNoteTrigger = newNoteTrigger,
                            onConsumedNewNoteTrigger = { newNoteTrigger = 0 },
                        )
                    }
                }
            }
        }

        val showDock = !showSettings &&
            !showPermissionCenter &&
            state.editingContact == null &&
            state.selectedContact == null &&
            !showDialpad &&
            !showRecorderSettings

        if (showDock) {
            FloatingPillNavBar(
                currentPage = pagerState.currentPage,
                progress = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                hazeState = hazeState,
                showLabels = state.showNavLabels,
                onSelectTab = { idx ->
                    scope.launch { pagerState.animateScrollToPage(idx) }
                },
                onFabClick = {
                    when (DialerTab.entries[pagerState.currentPage]) {
                        DialerTab.CONTACTS -> viewModel.openAddContact()
                        DialerTab.NOTES -> newNoteTrigger++
                        else -> showDialpad = true
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // Tap-outside scrim to dismiss Dialpad
        if (showDialpad) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.20f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        showDialpad = false
                        viewModel.clearDigits()
                    },
            )
        }

        AnimatedVisibility(
            visible = showDialpad,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            DialpadSheet(
                digits = state.dialpadDigits,
                matches = state.t9Matches,
                simCount = state.simCount,
                activeSimIndex = state.activeSimIndex,
                t9HighlightEnabled = state.featureFlags.t9MatchHighlighting,
                onToggleSim = viewModel::toggleActiveSim,
                onDigit = viewModel::appendDigit,
                onLongPressDigit = viewModel::triggerSpeedDial,
                onBackspace = viewModel::backspaceDigit,
                onClear = viewModel::clearDigits,
                onCall = { num, sim ->
                    if (isMmiOrUssdCode(num)) {
                        showDialpad = false
                        activeMmiCode = num.trim()
                        viewModel.clearDigits()
                    } else {
                        viewModel.placeCall(num, sim)
                        showDialpad = false
                    }
                },
                onAddContact = { num ->
                    showDialpad = false
                    viewModel.openAddContact(num)
                },
                onClose = {
                    showDialpad = false
                    viewModel.clearDigits()
                },
            )
        }

        val mmi = activeMmiCode
        if (mmi != null) {
            MmiUssdDialog(
                initialCode = mmi,
                simIndex = state.activeSimIndex,
                onFallbackDial = { code, sim -> viewModel.placeCall(code, sim) },
                onDismiss = { activeMmiCode = null },
            )
        }
    }
    }
}
