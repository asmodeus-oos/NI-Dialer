package com.asmodeus.dialer.ui.components

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalXColors

/**
 * Pure helper to detect MMI / USSD carrier codes (e.g., *#06#, *123#, *100*1#, #123#).
 */
fun isMmiOrUssdCode(raw: String): Boolean {
    val clean = raw.trim()
    if (clean.length < 3) return false
    return (clean.startsWith("*") || clean.startsWith("#")) && clean.endsWith("#")
}

private data class UssdMessage(val outgoing: Boolean, val text: String)

@SuppressLint("MissingPermission")
@Composable
fun MmiUssdDialog(
    initialCode: String,
    simIndex: Int,
    onFallbackDial: (String, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val context = LocalContext.current
    val appContext = context.applicationContext

    val messages = remember { mutableStateListOf<UssdMessage>() }
    var running by remember { mutableStateOf(true) }
    var replyDraft by remember { mutableStateOf("") }
    var copiedBanner by remember { mutableStateOf(false) }

    fun executeCode(code: String) {
        running = true
        messages.add(UssdMessage(outgoing = true, text = code))

        // Local device info code (*#06#)
        if (code.trim() == "*#06#") {
            val info = buildString {
                appendLine("DEVICE: ${Build.MANUFACTURER.uppercase()} ${Build.MODEL}")
                appendLine("ANDROID: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                runCatching {
                    val tm = appContext.getSystemService(TelephonyManager::class.java)
                    val sm = appContext.getSystemService(SubscriptionManager::class.java)
                    val subs = sm?.activeSubscriptionInfoList.orEmpty()
                    if (subs.isNotEmpty()) {
                        subs.forEach { s ->
                            appendLine("SIM ${s.simSlotIndex + 1}: ${s.carrierName} (${s.countryIso.uppercase()})")
                        }
                    } else if (tm != null) {
                        appendLine("OPERATOR: ${tm.networkOperatorName.ifBlank { "Unavailable" }}")
                    }
                    val imei = runCatching { tm?.imei }.getOrNull()
                    append("IMEI: ${imei ?: "Restricted by Android (system-only permission)"}")
                }.onFailure {
                    append("IMEI: Restricted by Android (system-only permission)")
                }
            }
            messages.add(UssdMessage(outgoing = false, text = info))
            running = false
            return
        }

        val sent = runCatching {
            val baseTm = appContext.getSystemService(TelephonyManager::class.java) ?: return@runCatching false
            val sm = appContext.getSystemService(SubscriptionManager::class.java)
            val targetSub = sm?.activeSubscriptionInfoList?.getOrNull(simIndex)?.subscriptionId
            val tm = if (targetSub != null) baseTm.createForSubscriptionId(targetSub) else baseTm

            val callback = object : TelephonyManager.UssdResponseCallback() {
                override fun onReceiveUssdResponse(telephonyManager: TelephonyManager?, request: String?, response: CharSequence?) {
                    messages.add(UssdMessage(outgoing = false, text = response?.toString().orEmpty().ifBlank { "Empty carrier response." }))
                    running = false
                }

                override fun onReceiveUssdResponseFailed(telephonyManager: TelephonyManager?, request: String?, failureCode: Int) {
                    val reason = when (failureCode) {
                        TelephonyManager.USSD_RETURN_FAILURE -> "Carrier returned failure."
                        TelephonyManager.USSD_ERROR_SERVICE_UNAVAIL -> "MMI/USSD service unavailable on this SIM."
                        else -> "Failed (code $failureCode). You can dial directly via carrier."
                    }
                    messages.add(UssdMessage(outgoing = false, text = reason))
                    running = false
                }
            }
            tm.sendUssdRequest(code, callback, Handler(Looper.getMainLooper()))
            true
        }.getOrDefault(false)

        if (!sent) {
            messages.add(UssdMessage(outgoing = false, text = "Direct USSD request unsupported here. Use carrier dial fallback below."))
            running = false
        }
    }

    LaunchedEffect(initialCode) {
        executeCode(initialCode)
    }

    Dialog(onDismissRequest = onDismiss) {
        TactileCard(
            variant = TactileCardVariant.Hero,
            cornerRadius = ClickTokens.Radius.hero,
            contentPadding = 20.dp,
            modifier = Modifier.fillMaxWidth().imePadding(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(colors.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (initialCode.trim() == "*#06#") Icons.Filled.PhoneAndroid else Icons.Filled.Terminal,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column {
                            Text(
                                text = if (initialCode.trim() == "*#06#") "Device Info (MMI)" else "Carrier USSD · SIM ${simIndex + 1}",
                                fontFamily = font,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp,
                            )
                            Text(
                                text = initialCode,
                                fontFamily = GeistMonoFamily,
                                color = colors.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    TactileFab(onClick = onDismiss, size = 38.dp, variant = TactileFabVariant.Surface, contentDescription = "Close") {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(17.dp))
                    }
                }

                // Message Session Log
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp, max = 260.dp)
                        .clip(RoundedCornerShape(ClickTokens.Radius.compact))
                        .background(colors.surfaceRecessed)
                        .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.compact))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    messages.forEach { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.outgoing) Arrangement.End else Arrangement.Start,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (msg.outgoing) colors.accentSoft else colors.surface)
                                    .border(
                                        1.dp,
                                        if (msg.outgoing) colors.accent.copy(alpha = 0.35f) else colors.surfaceButtonBorder,
                                        RoundedCornerShape(14.dp),
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = msg.text,
                                    fontFamily = GeistMonoFamily,
                                    color = if (msg.outgoing) colors.accent else colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (msg.outgoing) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }

                    if (running) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.accent)
                            Text("Running MMI/USSD code...", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 11.sp)
                        }
                    }
                }

                // Interactive Reply Box (for multi-step carrier menus like *123# -> reply "1")
                if (initialCode.trim() != "*#06#") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                .background(colors.surfaceRecessed)
                                .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.pill))
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                        ) {
                            if (replyDraft.isEmpty()) {
                                Text("Reply / send next code...", fontFamily = font, color = colors.textTertiary, fontSize = 12.5.sp)
                            }
                            BasicTextField(
                                value = replyDraft,
                                onValueChange = { replyDraft = it },
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 13.sp),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        TactileFab(
                            onClick = {
                                val next = replyDraft.trim()
                                if (next.isNotEmpty() && !running) {
                                    replyDraft = ""
                                    executeCode(next)
                                }
                            },
                            size = 44.dp,
                            variant = TactileFabVariant.Accent,
                            enabled = replyDraft.isNotBlank() && !running,
                            contentDescription = "Send reply",
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Footer Actions: Copy Response + Carrier Dial Fallback
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                            .background(colors.surfaceButton)
                            .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.pill))
                            .tactileClickable {
                                val lastReply = messages.lastOrNull { !it.outgoing }?.text ?: initialCode
                                val cm = appContext.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("MMI Response", lastReply))
                                copiedBanner = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(15.dp))
                            Text(if (copiedBanner) "COPIED" else "COPY", fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (initialCode.trim() != "*#06#") {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                .background(colors.accentSoft)
                                .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(ClickTokens.Radius.pill))
                                .tactileClickable {
                                    onDismiss()
                                    onFallbackDial(initialCode, simIndex)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("DIAL DIRECT", fontFamily = GeistMonoFamily, color = colors.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
