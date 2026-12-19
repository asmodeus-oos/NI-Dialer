package com.asmodeus.dialer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.People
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmodeus.dialer.ui.theme.ClickFx
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalSoundsEnabled
import com.asmodeus.dialer.ui.theme.LocalVibrationStrength
import com.asmodeus.dialer.ui.theme.LocalXColors
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.material3.material3
import kotlin.math.abs

enum class DialerTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    RECENTS("Recents", Icons.Filled.History, Icons.Outlined.History),
    CONTACTS("Contacts", Icons.Filled.People, Icons.Outlined.People),
    RECORDINGS("NI-Rec", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
    NOTES("Notes", Icons.Filled.EditNote, Icons.Outlined.EditNote),
}

/**
 * Exact Click Liquid Glass 64dp Floating Capsule Navbar (4 tabs: Recents · Contacts · NI-Rec · Notes):
 * - Real Haze 2.2.0 refractive Liquid Glass surface with Click's directional specular top-rim
 * - 120fps RenderThread sliding active glass pill via graphicsLayer { translationX }
 * - Optional Settings-controlled tab labels (showLabels)
 * - Floating 56dp Click Accent TactileFab above-right (Dialpad / Add Contact / Add Note)
 */
@Composable
fun FloatingPillNavBar(
    currentPage: Int,
    progress: () -> Float,
    hazeState: HazeState,
    showLabels: Boolean,
    onSelectTab: (Int) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val vibStrength = LocalVibrationStrength.current
    val soundsOn = LocalSoundsEnabled.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tabs = DialerTab.entries
    val selectedTab = tabs.getOrElse(currentPage) { DialerTab.RECENTS }
    val dockShape = remember { RoundedCornerShape(percent = 50) }
    // True Android 13 GPU RenderEffect Gaussian frosted blur (exact Twitter navbar look!)
    val dockBlurStyle = remember(colors.isDark) {
        HazeBlurStyle {
            blurEnabled(true)
            blurRadius(20.dp)
            noiseFactor(0.03f)
            backgroundColor(if (colors.isDark) Color(0xFF14181E) else Color(0xFFF2F3F5))
        }
    }
    val dockFrostVeil = if (colors.isDark) Color(0x8814181E) else Color(0x78F4F5F7)
    val activeGlassFill = if (colors.isDark) Color(0x28FFFFFF) else Color(0xD9FFFFFF)
    val activeGlassRimTop = if (colors.isDark) Color(0x45FFFFFF) else Color.White
    val activeGlassRimBottom = if (colors.isDark) Color(0x1AFFFFFF) else Color(0x18000000)
    val dockOuterRim = if (colors.isDark) {
        Brush.verticalGradient(listOf(Color(0x52FFFFFF), Color(0x1FFFFFFF)))
    } else {
        Brush.verticalGradient(listOf(Color(0xF2FFFFFF), Color(0x26000000)))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (selectedTab != DialerTab.RECORDINGS) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = ClickTokens.Component.dockMarginH, bottom = 12.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                val fabIcon = when (selectedTab) {
                    DialerTab.CONTACTS -> Icons.Filled.PersonAdd
                    DialerTab.NOTES -> Icons.Filled.EditNote
                    else -> Icons.Filled.Dialpad
                }
                val fabDesc = when (selectedTab) {
                    DialerTab.CONTACTS -> "Add Contact"
                    DialerTab.NOTES -> "Add Call Note"
                    else -> "Dialpad"
                }
                TactileFab(
                    onClick = onFabClick,
                    size = ClickTokens.Component.fabSize,
                    variant = TactileFabVariant.Accent,
                    useLiquidGlass = true,
                    contentDescription = fabDesc,
                ) {
                    Icon(
                        imageVector = fabIcon,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        // Exact Click 64dp Twitter-style Liquid Glass Floating Capsule Dock (no interior shadow bleed!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ClickTokens.Component.dockMarginH)
                .height(ClickTokens.Component.dockHeight)
                .clip(dockShape)
                .hazeBlur(
                    input = HazeInput.Sources(hazeState),
                    style = dockBlurStyle,
                )
                .background(dockFrostVeil)
                .border(
                    width = 1.dp,
                    brush = dockOuterRim,
                    shape = dockShape,
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tabCount = tabs.size
                val tabWidthPx = constraints.maxWidth.toFloat() / tabCount
                val tabWidthDp = maxWidth / tabCount
                val indicatorHeightDp = maxHeight

                // 120fps RenderThread sliding Liquid Glass active lens
                Box(
                    modifier = Modifier
                        .width(tabWidthDp)
                        .height(indicatorHeightDp)
                        .graphicsLayer {
                            val p = progress().coerceIn(0f, (tabCount - 1).toFloat())
                            val visualP = if (isRtl) (tabCount - 1 - p) else p
                            translationX = visualP * tabWidthPx
                        }
                        .clip(CircleShape)
                        .background(activeGlassFill)
                        .border(
                            width = 0.75.dp,
                            brush = Brush.verticalGradient(listOf(activeGlassRimTop, activeGlassRimBottom)),
                            shape = CircleShape,
                        ),
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val isSelected = currentPage == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab,
                                ) {
                                    ClickFx.perform(context, haptics, ClickTokens.Feedback.SNAP, vibStrength, soundsOn)
                                    onSelectTab(index)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = tab.unselectedIcon,
                                        contentDescription = tab.title,
                                        tint = colors.textSecondary,
                                        modifier = Modifier
                                            .size(if (showLabels) 20.dp else 23.dp)
                                            .graphicsLayer {
                                                val dist = abs(progress() - index)
                                                alpha = (dist * 1.4f).coerceIn(0f, 1f)
                                            },
                                    )
                                    Icon(
                                        imageVector = tab.selectedIcon,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier
                                            .size(if (showLabels) 21.dp else 24.dp)
                                            .graphicsLayer {
                                                val dist = abs(progress() - index)
                                                val a = (1f - dist * 1.4f).coerceIn(0f, 1f)
                                                alpha = a
                                                val s = 0.92f + 0.10f * a
                                                scaleX = s
                                                scaleY = s
                                            },
                                    )
                                }
                                if (showLabels) {
                                    Text(
                                        text = tab.title,
                                        fontFamily = font,
                                        color = if (isSelected) colors.accent else colors.textSecondary,
                                        fontSize = 9.5.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
