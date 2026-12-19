package com.asmodeus.dialer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalXColors

/**
 * Reusable Click-styled Choose SIM popup dialog shared across Recents, Contacts, and Notes.
 */
@Composable
fun SimPickerDialog(
    title: String,
    number: String,
    onSelectSim: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val displayTitle = title.ifBlank { number }

    Dialog(onDismissRequest = onDismiss) {
        TactileCard(
            variant = TactileCardVariant.Hero,
            cornerRadius = ClickTokens.Radius.card,
            contentPadding = 18.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Choose SIM",
                    fontFamily = GeistMonoFamily,
                    color = colors.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = displayTitle,
                    fontFamily = font,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (number.isNotBlank() && number != displayTitle) {
                    Text(number, fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 12.sp)
                }
                ButtonInButton(
                    text = "Call with SIM 1",
                    onClick = { onSelectSim(0) },
                    outerColor = Color.Unspecified,
                    discColor = colors.accent,
                    textColor = colors.textPrimary,
                    innerGlyph = {
                        Icon(
                            imageVector = Icons.Filled.SimCard,
                            contentDescription = null,
                            tint = colors.onAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
                ButtonInButton(
                    text = "Call with SIM 2",
                    onClick = { onSelectSim(1) },
                    outerColor = Color.Unspecified,
                    discColor = colors.accent,
                    textColor = colors.textPrimary,
                    innerGlyph = {
                        Icon(
                            imageVector = Icons.Filled.SimCard,
                            contentDescription = null,
                            tint = colors.onAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
        }
    }
}
