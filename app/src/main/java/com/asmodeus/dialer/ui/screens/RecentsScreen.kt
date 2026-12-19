package com.asmodeus.dialer.ui.screens

import android.provider.CallLog
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.asmodeus.dialer.data.CallLogEntry
import com.asmodeus.dialer.ui.components.ButtonInButton
import com.asmodeus.dialer.ui.components.ContactAvatar
import com.asmodeus.dialer.ui.components.DialerHeader
import com.asmodeus.dialer.ui.components.SimPickerDialog
import com.asmodeus.dialer.ui.components.TactileCard
import com.asmodeus.dialer.ui.components.TactileCardVariant
import com.asmodeus.dialer.ui.components.TactileFab
import com.asmodeus.dialer.ui.components.TactileFabVariant
import com.asmodeus.dialer.ui.components.TactileListCard
import com.asmodeus.dialer.ui.components.TactileListIconButton
import com.asmodeus.dialer.ui.components.tactileClickable
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalXColors
import com.asmodeus.dialer.viewmodel.RecentsFilter
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun RecentsScreen(
    logs: List<CallLogEntry>,
    filter: RecentsFilter,
    simCount: Int,
    showSetupBanner: Boolean,
    missingPermissionsCount: Int,
    onOpenPermissionCenter: () -> Unit,
    onSelectFilter: (RecentsFilter) -> Unit,
    onCall: (String, Int?) -> Unit,
    onOpenContactInfo: (String, String?) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val headerHaze = rememberHazeState()
    var simPickerTarget by remember { mutableStateOf<CallLogEntry?>(null) }

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().hazeSource(headerHaze),
            contentPadding = PaddingValues(
                start = ClickTokens.Space.screenPad,
                end = ClickTokens.Space.screenPad,
                top = 168.dp,
                bottom = 156.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showSetupBanner) {
                item(key = "setup_banner", contentType = "banner") {
                    TactileCard(
                        variant = TactileCardVariant.Standard,
                        cornerRadius = ClickTokens.Radius.compact,
                        contentPadding = 12.dp,
                        onClick = onOpenPermissionCenter,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Setup Default Dialer & Permissions", fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(
                                    "$missingPermissionsCount item(s) needed for full In-Call UI & Bubble",
                                    fontFamily = font,
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                    .background(colors.accent)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text("SETUP", fontFamily = GeistMonoFamily, color = colors.onAccent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (logs.isEmpty()) {
                item(key = "empty_logs") {
                    Box(modifier = Modifier.fillParentMaxHeight(0.6f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No recent calls", fontFamily = font, color = colors.textSecondary, fontSize = 14.sp)
                    }
                }
            } else {
                items(logs, key = { it.id }, contentType = { "call_log" }) { entry ->
                    CallLogTactileRow(
                        entry = entry,
                        onOpenInfo = { onOpenContactInfo(entry.number, entry.name) },
                        onCall = {
                            if (simCount > 1) {
                                simPickerTarget = entry
                            } else {
                                onCall(entry.number, 0)
                            }
                        },
                    )
                }
            }
        }

        // Floating Twitter-style frosted Liquid Glass top bar with ALL CALLS / MISSED inside it
        DialerHeader(
            title = "Recents",
            onToggleTheme = onToggleTheme,
            onOpenSettings = onOpenSettings,
            blurSourceState = headerHaze,
            modifier = Modifier.align(Alignment.TopCenter),
            bottomContent = {
                TactileCard(
                    variant = TactileCardVariant.Recessed,
                    cornerRadius = ClickTokens.Radius.pill,
                    contentPadding = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ClickTokens.Space.screenPad)
                        .padding(bottom = 10.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(RecentsFilter.ALL to "ALL CALLS", RecentsFilter.MISSED to "MISSED").forEach { (f, label) ->
                            val active = f == filter
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                    .background(if (active) colors.surface else Color.Transparent)
                                    .tactileClickable(feedback = ClickTokens.Feedback.SNAP) { onSelectFilter(f) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = font,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.7.sp,
                                    color = if (active) colors.accent else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            },
        )
    }

    val target = simPickerTarget
    if (target != null) {
        SimPickerDialog(
            title = target.name?.takeIf { it.isNotBlank() } ?: target.number,
            number = target.number,
            onSelectSim = { sim ->
                simPickerTarget = null
                onCall(target.number, sim)
            },
            onDismiss = { simPickerTarget = null },
        )
    }
}

@Composable
private fun CallLogTactileRow(
    entry: CallLogEntry,
    onOpenInfo: () -> Unit,
    onCall: () -> Unit,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val isMissed = entry.type == CallLog.Calls.MISSED_TYPE || entry.type == CallLog.Calls.REJECTED_TYPE
    val titleBase = entry.name?.takeIf { it.isNotBlank() } ?: entry.number.ifBlank { "Unknown" }
    val title = if (entry.groupCount > 1) "$titleBase (${entry.groupCount})" else titleBase
    val dirIcon = when (entry.type) {
        CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Filled.CallMade
        CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> Icons.AutoMirrored.Filled.CallMissed
        else -> Icons.AutoMirrored.Filled.CallReceived
    }
    val dirText = when (entry.type) {
        CallLog.Calls.OUTGOING_TYPE -> "OUT"
        CallLog.Calls.MISSED_TYPE -> "MISSED"
        CallLog.Calls.REJECTED_TYPE -> "DECLINED"
        else -> "IN"
    }
    val durText = if (entry.formattedDuration.isNotEmpty()) " · ${entry.formattedDuration}" else ""
    val simText = entry.simSlotLabel?.let { " · $it" }.orEmpty()

    TactileListCard(
        cornerRadius = ClickTokens.Radius.card,
        contentPadding = 12.dp,
        onClick = onOpenInfo,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ContactAvatar(
                name = title,
                photoUri = null,
                size = 42.dp,
                fontSize = 15.sp,
                isMissed = isMissed,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = font,
                    color = if (isMissed) colors.dangerRed else colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = dirIcon,
                        contentDescription = null,
                        tint = if (isMissed) colors.dangerRed else colors.accent,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = "$dirText$durText$simText · ${entry.formattedTime}",
                        fontFamily = GeistMonoFamily,
                        color = colors.textSecondary,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TactileListIconButton(
                onClick = onCall,
                size = 40.dp,
                variant = TactileFabVariant.Accent,
                contentDescription = "Call",
            ) {
                Icon(Icons.Filled.Call, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(17.dp))
            }
        }
    }
}
