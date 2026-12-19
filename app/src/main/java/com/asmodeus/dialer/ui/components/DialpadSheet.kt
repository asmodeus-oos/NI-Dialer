package com.asmodeus.dialer.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmodeus.dialer.data.ContactEntry
import com.asmodeus.dialer.ui.theme.ClickFx
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalDialpadTonesEnabled
import com.asmodeus.dialer.ui.theme.LocalSoundsEnabled
import com.asmodeus.dialer.ui.theme.LocalVibrationStrength
import com.asmodeus.dialer.ui.theme.LocalXColors

private val DIALPAD_ROWS = listOf(
    listOf("1" to "", "2" to "ABC", "3" to "DEF"),
    listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
    listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
    listOf("*" to "", "0" to "+", "#" to ""),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialpadSheet(
    digits: String,
    matches: List<ContactEntry>,
    simCount: Int,
    activeSimIndex: Int,
    t9HighlightEnabled: Boolean = true,
    onToggleSim: () -> Unit,
    onDigit: (String) -> Unit,
    onLongPressDigit: (String) -> Unit = {},
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onCall: (String, Int?) -> Unit,
    onAddContact: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val vibStrength = LocalVibrationStrength.current
    val soundsOn = LocalSoundsEnabled.current
    val dtmfOn = LocalDialpadTonesEnabled.current
    val sheetShape = remember { RoundedCornerShape(ClickTokens.Radius.hero) }
    val shadowSpot = Color.Black.copy(alpha = if (colors.isDark) 0.60f else 0.18f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .shadow(14.dp, sheetShape, clip = false, ambientColor = shadowSpot, spotColor = shadowSpot)
            .clip(sheetShape)
            .background(colors.surfaceElevated)
            .border(1.dp, Brush.verticalGradient(listOf(colors.glassRimTop, colors.glassRimSide)), sheetShape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (matches.isNotEmpty()) {
            val top = matches.first()
            TactileCard(
                variant = TactileCardVariant.Recessed,
                contentPadding = 10.dp,
                onClick = { onCall(top.numbers.firstOrNull() ?: digits, activeSimIndex) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(top.name.take(1).uppercase(), color = colors.accent, fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(top.name, color = colors.textPrimary, fontFamily = font, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val rawNum = top.numbers.firstOrNull().orEmpty()
                        val highlighted = remember(rawNum, digits, t9HighlightEnabled, colors.accent, colors.textSecondary) {
                            val idx = if (t9HighlightEnabled && digits.isNotEmpty()) rawNum.indexOf(digits) else -1
                            if (idx >= 0) {
                                buildAnnotatedString {
                                    append(rawNum.substring(0, idx))
                                    withStyle(SpanStyle(color = colors.accent, fontWeight = FontWeight.Bold)) {
                                        append(rawNum.substring(idx, idx + digits.length))
                                    }
                                    append(rawNum.substring(idx + digits.length))
                                }
                            } else {
                                buildAnnotatedString { append(rawNum) }
                            }
                        }
                        Text(highlighted, color = colors.textSecondary, fontFamily = GeistMonoFamily, fontSize = 11.sp)
                    }
                    Icon(Icons.Filled.Call, contentDescription = "Call match", tint = colors.accent, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TactileFab(onClick = onClose, size = 36.dp, variant = TactileFabVariant.Surface, contentDescription = "Close") {
                Icon(Icons.Filled.Close, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
            }
            Text(
                text = digits.ifEmpty { "Enter number" },
                fontFamily = GeistMonoFamily,
                color = if (digits.isEmpty()) colors.textTertiary else colors.textPrimary,
                fontSize = if (digits.length > 13) 18.sp else 22.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            if (digits.isNotEmpty()) {
                TactileFab(onClick = { onAddContact(digits) }, size = 38.dp, variant = TactileFabVariant.Surface, contentDescription = "Save") {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(4.dp))
                // Tap: delete last digit · Long-press: clear entire typed number
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceButton)
                        .border(1.dp, colors.surfaceButtonBorder, CircleShape)
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                ClickFx.perform(context, haptics, ClickTokens.Feedback.TICK, vibStrength, soundsOn)
                                onBackspace()
                            },
                            onLongClick = {
                                ClickFx.perform(context, haptics, ClickTokens.Feedback.COMMIT, vibStrength, soundsOn)
                                onClear()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace (hold to clear all)", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            DIALPAD_ROWS.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    row.forEach { (num, sub) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(ClickTokens.Radius.compact))
                                .background(colors.surfaceRecessed)
                                .border(1.dp, colors.glassRimSide, RoundedCornerShape(ClickTokens.Radius.compact))
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        ClickFx.perform(context, haptics, ClickTokens.Feedback.TICK, vibStrength, soundsOn)
                                        ClickFx.playDtmf(num, dtmfOn)
                                        onDigit(num)
                                    },
                                    onLongClick = {
                                        ClickFx.perform(context, haptics, ClickTokens.Feedback.COMMIT, vibStrength, soundsOn)
                                        onLongPressDigit(num)
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(num, fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                                if (sub.isNotEmpty()) {
                                    Text(sub, fontFamily = font, color = colors.textSecondary, fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.7.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ButtonInButton(
                text = "Call",
                onClick = { if (digits.isNotBlank()) onCall(digits, activeSimIndex) },
                enabled = digits.isNotBlank(),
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
                    contentDescription = "Switch Active SIM",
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
        }
    }
}
