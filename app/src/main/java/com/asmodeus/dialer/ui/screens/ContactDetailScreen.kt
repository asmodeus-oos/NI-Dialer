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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmodeus.dialer.data.CallLogEntry
import com.asmodeus.dialer.data.ContactChannels
import com.asmodeus.dialer.data.ContactEntry
import com.asmodeus.dialer.ui.components.ButtonInButton
import com.asmodeus.dialer.ui.components.ContactAvatar
import com.asmodeus.dialer.ui.components.TactileCard
import com.asmodeus.dialer.ui.components.TactileCardVariant
import com.asmodeus.dialer.ui.components.TactileFab
import com.asmodeus.dialer.ui.components.TactileFabVariant
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalXColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ContactDetailScreen(
    contact: ContactEntry,
    channels: ContactChannels,
    recentLogs: List<CallLogEntry>,
    isBlocked: Boolean,
    simCount: Int,
    activeSimIndex: Int,
    onToggleSim: () -> Unit,
    onBack: () -> Unit,
    onCall: (String, Int?) -> Unit,
    onSendSms: (String) -> Unit,
    onWhatsAppVoice: (Long, Boolean) -> Unit,
    onWhatsAppVideo: (Long, Boolean) -> Unit,
    onWhatsAppChat: (Long?, String, Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onToggleBlock: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val primaryNum = contact.numbers.firstOrNull().orEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        // Top Action Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ClickTokens.Space.screenPad, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TactileFab(onClick = onBack, size = 38.dp, variant = TactileFabVariant.Surface, contentDescription = "Back") {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(17.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (contact.id > 0L) {
                    TactileFab(onClick = onToggleFavorite, size = 38.dp, variant = TactileFabVariant.Surface, contentDescription = "Favorite") {
                        Icon(
                            imageVector = if (contact.starred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = if (contact.starred) colors.accent else colors.textPrimary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
                TactileFab(onClick = onEdit, size = 38.dp, variant = TactileFabVariant.Surface, contentDescription = if (contact.id > 0L) "Edit" else "Save Contact") {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = colors.accent, modifier = Modifier.size(17.dp))
                }
                TactileFab(onClick = onShare, size = 38.dp, variant = TactileFabVariant.Surface, contentDescription = "Share") {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(17.dp))
                }
                TactileFab(
                    onClick = { if (primaryNum.isNotBlank()) onToggleBlock(primaryNum) },
                    size = 38.dp,
                    variant = if (isBlocked) TactileFabVariant.Danger else TactileFabVariant.Surface,
                    contentDescription = "Block",
                ) {
                    Icon(Icons.Filled.Block, contentDescription = null, tint = if (isBlocked) Color.White else colors.textPrimary, modifier = Modifier.size(17.dp))
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 64.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero Profile Card (R40dp)
            item(key = "hero") {
                TactileCard(variant = TactileCardVariant.Hero, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        ContactAvatar(
                            name = contact.name,
                            photoUri = contact.photoUri,
                            size = 128.dp,
                            fontSize = 42.sp,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(contact.name, fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 21.sp)
                        Spacer(Modifier.height(3.dp))
                        Text(primaryNum, fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 13.sp)
                        Spacer(Modifier.height(16.dp))

                        // Primary Call + SIM Toggle + SMS Row
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            ButtonInButton(
                                text = "Call",
                                onClick = { if (primaryNum.isNotBlank()) onCall(primaryNum, activeSimIndex) },
                                enabled = primaryNum.isNotBlank(),
                                outerColor = colors.surfaceButton,
                                discColor = colors.accent,
                                textColor = colors.textPrimary,
                                innerGlyph = { Icon(Icons.Filled.Call, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp)) },
                                modifier = Modifier.weight(1f),
                            )
                            if (simCount > 1) {
                                TactileFab(
                                    onClick = onToggleSim,
                                    size = 56.dp,
                                    variant = TactileFabVariant.Surface,
                                    contentDescription = "Switch SIM",
                                ) {
                                    Text(
                                        text = "SIM ${activeSimIndex + 1}",
                                        fontFamily = GeistMonoFamily,
                                        color = colors.accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                            TactileFab(
                                onClick = { if (primaryNum.isNotBlank()) onSendSms(primaryNum) },
                                size = 56.dp,
                                variant = TactileFabVariant.Surface,
                                contentDescription = "Send SMS",
                            ) {
                                Icon(Icons.Filled.Sms, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }

            // WhatsApp Card (automatically shown when detected on contact!)
            if (channels.hasWhatsApp) {
                item(key = "whatsapp") {
                    TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("WHATSAPP DETECTED", fontFamily = font, color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (channels.waVoiceDataId != null) {
                                    ButtonInButton(
                                        text = "Voice Call",
                                        onClick = { onWhatsAppVoice(channels.waVoiceDataId, false) },
                                        outerColor = colors.surfaceRecessed,
                                        discColor = colors.accent,
                                        textColor = colors.textPrimary,
                                        innerGlyph = { Icon(Icons.Filled.Call, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                TactileFab(
                                    onClick = { onWhatsAppChat(channels.waChatDataId, primaryNum, false) },
                                    size = 56.dp,
                                    variant = TactileFabVariant.Surface,
                                    contentDescription = "WhatsApp Message",
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                }
                                if (channels.waVideoDataId != null) {
                                    TactileFab(
                                        onClick = { onWhatsAppVideo(channels.waVideoDataId, false) },
                                        size = 56.dp,
                                        variant = TactileFabVariant.Surface,
                                        contentDescription = "WhatsApp Video",
                                    ) {
                                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // WhatsApp Business Card (automatically shown when detected on contact!)
            if (channels.hasWhatsAppBusiness) {
                item(key = "whatsapp_business") {
                    TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Business, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                                Text("WHATSAPP BUSINESS DETECTED", fontFamily = font, color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (channels.waBizVoiceDataId != null) {
                                    ButtonInButton(
                                        text = "WA Biz Call",
                                        onClick = { onWhatsAppVoice(channels.waBizVoiceDataId, true) },
                                        outerColor = colors.surfaceRecessed,
                                        discColor = colors.accent,
                                        textColor = colors.textPrimary,
                                        innerGlyph = { Icon(Icons.Filled.Call, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                TactileFab(
                                    onClick = { onWhatsAppChat(channels.waBizChatDataId, primaryNum, true) },
                                    size = 56.dp,
                                    variant = TactileFabVariant.Surface,
                                    contentDescription = "WA Business Message",
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                }
                                if (channels.waBizVideoDataId != null) {
                                    TactileFab(
                                        onClick = { onWhatsAppVideo(channels.waBizVideoDataId, true) },
                                        size = 56.dp,
                                        variant = TactileFabVariant.Surface,
                                        contentDescription = "WA Business Video",
                                    ) {
                                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // All Phone Numbers
            item(key = "numbers") {
                TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("PHONE NUMBERS", fontFamily = font, color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
                        contact.numbers.forEach { num ->
                            TactileCard(
                                variant = TactileCardVariant.Recessed,
                                contentPadding = 12.dp,
                                onClick = { onCall(num, 0) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(num, fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    TactileFab(onClick = { onSendSms(num) }, size = 36.dp, variant = TactileFabVariant.Surface, contentDescription = "SMS") {
                                        Icon(Icons.Filled.Sms, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    TactileFab(onClick = { onCall(num, 0) }, size = 36.dp, variant = TactileFabVariant.Accent, contentDescription = "Call") {
                                        Icon(Icons.Filled.Call, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Call History for this contact
            if (recentLogs.isNotEmpty()) {
                item(key = "history_hdr") {
                    Text(
                        text = "RECENT CALL HISTORY",
                        fontFamily = font,
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                    )
                }
                items(recentLogs, key = { it.id }) { log ->
                    val isMissed = log.type == CallLog.Calls.MISSED_TYPE || log.type == CallLog.Calls.REJECTED_TYPE
                    val icon = when (log.type) {
                        CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Filled.CallMade
                        CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> Icons.AutoMirrored.Filled.CallMissed
                        else -> Icons.AutoMirrored.Filled.CallReceived
                    }
                    val dateStr = log.formattedDateTime.ifEmpty { log.formattedTime }
                    TactileCard(variant = TactileCardVariant.Recessed, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = null, tint = if (isMissed) colors.dangerRed else colors.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(dateStr, fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text("${log.durationSec}s", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
