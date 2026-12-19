package com.asmodeus.dialer.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmodeus.dialer.BuildConfig
import com.asmodeus.dialer.data.ContactAccount
import com.asmodeus.dialer.data.DialerFeatureFlags
import com.asmodeus.dialer.ui.components.ButtonInButton
import com.asmodeus.dialer.ui.components.TactileCard
import com.asmodeus.dialer.ui.components.TactileCardVariant
import com.asmodeus.dialer.ui.components.TactileFab
import com.asmodeus.dialer.ui.components.TactileFabVariant
import com.asmodeus.dialer.ui.components.TactileSwitch
import com.asmodeus.dialer.ui.components.tactileClickable
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalXColors
import com.asmodeus.dialer.ui.theme.parseHexColorOrNull

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    themeMode: String,
    accentHex: String,
    monetEnabled: Boolean,
    fontMode: String,
    customFontName: String,
    fontScale: Float,
    showNavLabels: Boolean,
    liquidGlassMode: String,
    vibrationStrength: Int,
    soundsEnabled: Boolean,
    dialpadTonesEnabled: Boolean,
    missedCallNotifEnabled: Boolean,
    ongoingCallNotifEnabled: Boolean,
    permissionSummary: PermissionStatusSummary,
    googleAccounts: List<ContactAccount>,
    syncStatusMessage: String?,
    blockedCount: Int,
    featureFlags: DialerFeatureFlags,
    onUpdateFeatureFlags: ((DialerFeatureFlags) -> DialerFeatureFlags) -> Unit,
    onThemeChange: (String) -> Unit,
    onAccentHexChange: (String) -> Unit,
    onMonetToggle: (Boolean) -> Unit,
    onFontModeChange: (String) -> Unit,
    onImportFont: (Uri, String) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onShowNavLabelsToggle: (Boolean) -> Unit,
    onLiquidGlassModeChange: (String) -> Unit,
    onVibrationStrengthChange: (Int) -> Unit,
    onSoundsToggle: (Boolean) -> Unit,
    onDialpadTonesToggle: (Boolean) -> Unit,
    onMissedCallNotifToggle: (Boolean) -> Unit,
    onOngoingCallNotifToggle: (Boolean) -> Unit,
    onOpenPermissionCenter: () -> Unit,
    onSyncGoogleContacts: () -> Unit,
    onOpenRecordings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val context = LocalContext.current

    var hexDraft by remember(accentHex) { mutableStateOf(accentHex.uppercase()) }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: "custom_font.ttf"
            onImportFont(uri, name)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ClickTokens.Space.screenPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TactileFab(onClick = onBack, size = 38.dp, variant = TactileFabVariant.Surface, contentDescription = "Back") {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(17.dp))
            }
            Text("Settings", fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ClickTokens.Space.screenPad, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Permission Center & Notifications
            TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("PERMISSIONS & NOTIFICATIONS", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    ButtonInButton(
                        text = "Permission Center (${permissionSummary.grantedCount}/${permissionSummary.totalCount})",
                        onClick = onOpenPermissionCenter,
                        outerColor = colors.surfaceRecessed,
                        discColor = colors.accent,
                        textColor = colors.textPrimary,
                        innerGlyph = { Icon(Icons.Filled.Shield, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(17.dp)) },
                    )
                    SettingsSwitchRow("Missed Call Alerts", "Show notification with quick Call Back", missedCallNotifEnabled, onMissedCallNotifToggle)
                    SettingsSwitchRow("Ongoing Call Banner", "Persistent Mute, Speaker & Hang Up controls", ongoingCallNotifEnabled, onOngoingCallNotifToggle)
                    ButtonInButton(
                        text = "System Notification Channels",
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        outerColor = colors.surfaceRecessed,
                        discColor = colors.accent,
                        textColor = colors.textPrimary,
                        innerGlyph = { Icon(Icons.Filled.Notifications, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(17.dp)) },
                    )
                }
            }

            // 2. UI Sounds & Vibration Engine
            TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("SOUNDS & VIBRATION", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    SettingsSwitchRow("UI Tactile Sounds", "Crisp audio feedback on clicks & tab snaps", soundsEnabled, onSoundsToggle)
                    SettingsSwitchRow("Dialpad DTMF Tones", "Play keypad tones when dialing numbers", dialpadTonesEnabled, onDialpadTonesToggle)
                    Text("VIBRATION INTENSITY", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(0 to "Off", 1 to "Light", 2 to "Crisp", 3 to "Strong").forEach { (level, label) ->
                            val active = vibrationStrength == level
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                    .background(if (active) colors.accent else colors.surfaceRecessed)
                                    .tactileClickable(feedback = ClickTokens.Feedback.SNAP) { onVibrationStrengthChange(level) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, fontFamily = font, color = if (active) colors.onAccent else colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }

            // 3. Google Contacts Sync
            TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("GOOGLE CONTACTS SYNC", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    val gList = googleAccounts.filter { it.isGoogle }
                    Text(
                        text = if (gList.isEmpty()) "No Google account detected (grant Contacts & Accounts in Permission Center)" else gList.joinToString("\n") { "• ${it.label}" },
                        fontFamily = GeistMonoFamily,
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                    )
                    ButtonInButton(
                        text = "Sync Google Contacts Now",
                        onClick = onSyncGoogleContacts,
                        outerColor = colors.surfaceRecessed,
                        discColor = colors.accent,
                        textColor = colors.textPrimary,
                        innerGlyph = { Icon(Icons.Filled.CloudSync, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(17.dp)) },
                    )
                    if (!syncStatusMessage.isNullOrBlank()) {
                        Text(syncStatusMessage, fontFamily = GeistMonoFamily, color = colors.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 4. Appearance (OLED Dark / Warm Champagne Light / System)
            TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("APPEARANCE", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("dark" to "OLED Dark", "light" to "Champagne", "system" to "System").forEach { (key, label) ->
                            val active = themeMode == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                    .background(if (active) colors.accent else colors.surfaceRecessed)
                                    .tactileClickable(feedback = ClickTokens.Feedback.SNAP) { onThemeChange(key) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, fontFamily = font, color = if (active) colors.onAccent else colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                            }
                        }
                    }
                    SettingsSwitchRow("Navbar Tab Labels", "Show text labels under bottom Liquid Glass dock icons", showNavLabels, onShowNavLabelsToggle)
                    Text("LIQUID GLASS", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("off" to "Off", "subtle" to "Subtle", "full" to "Full").forEach { (key, label) ->
                            val active = liquidGlassMode.equals(key, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                    .background(if (active) colors.accent else colors.glassRecessedFill)
                                    .border(1.dp, if (active) colors.accent else colors.glassRimSide, RoundedCornerShape(ClickTokens.Radius.pill))
                                    .tactileClickable(feedback = ClickTokens.Feedback.SNAP) { onLiquidGlassModeChange(key) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, fontFamily = font, color = if (active) colors.onAccent else colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }

            // 5. Accent Color Engine (Click Presets + Rainbow Hue Spectrum + Custom HEX + Monet)
            TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("ACCENT COLOR", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)

                    SettingsSwitchRow("Android Monet Dynamic Color", "Follow wallpaper Material You accent", monetEnabled, onMonetToggle)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        ClickTokens.accentPresets.forEach { (hex, _) ->
                            val swatch = parseHexColorOrNull(hex) ?: Color(0xFFFF5500)
                            val selected = !monetEnabled && accentHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) colors.textPrimary else colors.glassRimSide,
                                        shape = CircleShape,
                                    )
                                    .tactileClickable(feedback = ClickTokens.Feedback.SNAP) {
                                        hexDraft = hex
                                        onAccentHexChange(hex)
                                    },
                            )
                        }
                    }

                    RainbowHueSlider(
                        onColorPicked = { pickedHex ->
                            hexDraft = pickedHex
                            onAccentHexChange(pickedHex)
                        },
                    )

                    TactileCard(variant = TactileCardVariant.Recessed, cornerRadius = ClickTokens.Radius.pill, contentPadding = 10.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(20.dp).clip(CircleShape).background(colors.accent))
                            Spacer(Modifier.width(10.dp))
                            BasicTextField(
                                value = hexDraft,
                                onValueChange = { raw ->
                                    val clean = raw.uppercase().take(7)
                                    hexDraft = clean
                                    if (parseHexColorOrNull(clean) != null && clean.length == 7) {
                                        onAccentHexChange(clean)
                                    }
                                },
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier.weight(1f),
                            )
                            Text("CUSTOM HEX", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 9.5.sp)
                        }
                    }
                }
            }

            // 6. Typography Engine
            TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("TYPOGRAPHY", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("geist" to "Geist", "system" to "System", "custom" to "Custom").forEach { (key, label) ->
                            val active = fontMode == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                    .background(if (active) colors.accent else colors.surfaceRecessed)
                                    .tactileClickable(feedback = ClickTokens.Feedback.SNAP) { onFontModeChange(key) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, fontFamily = font, color = if (active) colors.onAccent else colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                            }
                        }
                    }
                    ButtonInButton(
                        text = if (fontMode == "custom") "Font: $customFontName" else "Import Custom .TTF / .OTF",
                        onClick = { fontPicker.launch(arrayOf("font/*", "application/x-font-ttf", "application/octet-stream", "*/*")) },
                        outerColor = colors.surfaceRecessed,
                        discColor = colors.accent,
                        textColor = colors.textPrimary,
                        innerGlyph = { Icon(Icons.Filled.UploadFile, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(17.dp)) },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("FONT SIZE", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${(fontScale * 100).toInt()}%",
                            fontFamily = GeistMonoFamily,
                            color = colors.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Slider(
                        value = fontScale,
                        onValueChange = { onFontScaleChange((it * 20f).toInt() / 20f) },
                        valueRange = 0.80f..1.20f,
                        steps = 7,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.surfaceRecessed,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Compact 80%", fontFamily = GeistMonoFamily, color = colors.textTertiary, fontSize = 9.5.sp)
                        Text(
                            text = "Reset 100%",
                            fontFamily = GeistMonoFamily,
                            color = colors.accent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                .tactileClickable(feedback = ClickTokens.Feedback.TICK) { onFontScaleChange(1.0f) }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                        Text("Large 120%", fontFamily = GeistMonoFamily, color = colors.textTertiary, fontSize = 9.5.sp)
                    }
                }
            }

            // 7. Feature Flags & Smart Dialer Options
            TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("SMART DIALER & CONTACTS", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    SettingsSwitchRow("Group Consecutive Recents", "Collapse repeated calls like MOM (5)", featureFlags.groupConsecutiveRecents) { on ->
                        onUpdateFeatureFlags { it.copy(groupConsecutiveRecents = on) }
                    }
                    SettingsSwitchRow("Contacts A–Z Fast Scroller", "Show right-edge quick-jump letter rail", featureFlags.fastAlphaScroller) { on ->
                        onUpdateFeatureFlags { it.copy(fastAlphaScroller = on) }
                    }
                    SettingsSwitchRow("Dialpad Long-Press Shortcuts", "Hold 0 for +, 1 for Voicemail, 2–9 for Speed Dial", featureFlags.dialpadLongPressShortcuts) { on ->
                        onUpdateFeatureFlags { it.copy(dialpadLongPressShortcuts = on) }
                    }
                    SettingsSwitchRow("T9 Match Highlighting", "Highlight matching digits in Dialpad results", featureFlags.t9MatchHighlighting) { on ->
                        onUpdateFeatureFlags { it.copy(t9MatchHighlighting = on) }
                    }
                    SettingsSwitchRow("Sort Contacts by Last Name", "Order contact list by surname instead of first name", featureFlags.sortByLastName) { on ->
                        onUpdateFeatureFlags { it.copy(sortByLastName = on) }
                    }
                }
            }

            // 8. NI-Rec Recording & Blocking
            TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("CALL RECORDING & SCREENING", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    ButtonInButton(
                        text = "NI-Rec Recorder & Pairing",
                        onClick = onOpenRecordings,
                        outerColor = colors.surfaceRecessed,
                        discColor = colors.accent,
                        textColor = colors.textPrimary,
                        innerGlyph = { Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(17.dp)) },
                    )
                    Text("Blocked numbers screened: $blockedCount", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 10.5.sp)
                }
            }

            // 8. Click-Style Centered About & Licenses Card
            TactileCard(variant = TactileCardVariant.Hero, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(colors.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Phone, contentDescription = null, tint = colors.accent, modifier = Modifier.size(24.dp))
                    }
                    Text("NI-Dialer", fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} · com.asmodeus.dialer",
                        fontFamily = GeistMonoFamily,
                        color = colors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Precision Click tactile design, full native Contacts & Google Sync, complete In-Call UI, Call Notes, and rootless NI-Rec call recording.",
                        fontFamily = font,
                        color = colors.textSecondary,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("CLICK LIQUID GLASS", "GOOGLE SYNC", "NI-REC SHELL", "CALL NOTES", "ZERO AI").forEach { badge ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                    .background(colors.glassRecessedFill)
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Text(badge, fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(36.dp))
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Text(subtitle, fontFamily = font, color = colors.textSecondary, fontSize = 11.sp)
        }
        TactileSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun RainbowHueSlider(
    onColorPicked: (String) -> Unit,
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val rainbow = remember {
        Brush.horizontalGradient(
            listOf(
                Color(0xFFFF0000),
                Color(0xFFFF7F00),
                Color(0xFFFFFF00),
                Color(0xFF00FF00),
                Color(0xFF00FFFF),
                Color(0xFF0000FF),
                Color(0xFF8B00FF),
                Color(0xFFFF007F),
                Color(0xFFFF0000),
            )
        )
    }

    fun pickAt(x: Float) {
        val fraction = (x / widthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val hue = fraction * 360f
        val rgb = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.92f, 1.0f))
        val hex = String.format("#%06X", 0xFFFFFF and rgb)
        onColorPicked(hex)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .clip(CircleShape)
            .background(rainbow)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                detectTapGestures { offset -> pickAt(offset.x) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    pickAt(change.position.x)
                }
            },
    )
}
