package com.asmodeus.dialer.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.SoundEffectConstants
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.asmodeus.dialer.R
import java.io.File

val GeistFamily = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
    Font(R.font.geist_bold, FontWeight.Bold),
)

val GeistMonoFamily = FontFamily(
    Font(R.font.geist_mono_regular, FontWeight.Normal),
    Font(R.font.geist_mono_medium, FontWeight.Medium),
    Font(R.font.geist_mono_semibold, FontWeight.SemiBold),
    Font(R.font.geist_mono_bold, FontWeight.Bold),
)

/**
 * Exact Click Horological Tactile geometry tokens (from DESIGN.md / asmodeus-oos/click).
 */
object ClickTokens {
    object Radius {
        val hero: Dp = 40.dp
        val card: Dp = 32.dp
        val compact: Dp = 20.dp
        val sub: Dp = 16.dp
        val pill: Dp = 9999.dp
    }

    object Space {
        val xs: Dp = 6.dp
        val sm: Dp = 10.dp
        val md: Dp = 16.dp
        val lg: Dp = 24.dp
        val screenPad: Dp = 20.dp
        val cardInner: Dp = 20.dp
    }

    object Component {
        val buttonHeight: Dp = 56.dp
        val innerDiscSize: Dp = 44.dp
        val innerDiscMargin: Dp = 6.dp
        val dockHeight: Dp = 64.dp
        val dockMarginH: Dp = 20.dp
        val fabSize: Dp = 56.dp
        val minTarget: Dp = 48.dp
    }

    object Motion {
        val bouncySpring: SpringSpec<Float> = spring(stiffness = 380f, dampingRatio = 0.70f)
        val crispSpring: SpringSpec<Float> = spring(stiffness = 450f, dampingRatio = 0.85f)
        const val PRESS_SCALE = 0.96f
    }

    val accentPresets: List<Pair<String, String>> = listOf(
        "#FF5500" to "Vermilion",
        "#FF9900" to "Amber",
        "#CCFF00" to "Neon Lime",
        "#00E5FF" to "Cyan",
        "#8A3FFC" to "Royal Violet",
        "#FF2D55" to "Precision Rose",
        "#00E676" to "Emerald",
        "#8E95A2" to "Slate",
    )

    enum class Feedback { SNAP, COMMIT, TICK }
}

val LocalHapticsEnabled = staticCompositionLocalOf { true }
val LocalVibrationStrength = staticCompositionLocalOf { 2 } // 0=Off, 1=Light, 2=Crisp, 3=Strong
val LocalSoundsEnabled = staticCompositionLocalOf { true }
val LocalDialpadTonesEnabled = staticCompositionLocalOf { true }
val LocalAppFont = staticCompositionLocalOf<FontFamily> { GeistFamily }

object ClickFx {
    @Volatile
    private var dtmfGenerator: ToneGenerator? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val releaseRunnable = Runnable { releaseDtmf() }

    fun releaseDtmf() {
        runCatching { dtmfGenerator?.release() }
        dtmfGenerator = null
    }

    fun perform(
        context: Context?,
        haptics: HapticFeedback?,
        feedback: ClickTokens.Feedback,
        vibrationStrength: Int = 2,
        soundsEnabled: Boolean = true,
    ) {
        if (soundsEnabled && context != null) {
            runCatching {
                val am = context.getSystemService(AudioManager::class.java)
                val fx = when (feedback) {
                    ClickTokens.Feedback.SNAP -> SoundEffectConstants.CLICK
                    ClickTokens.Feedback.COMMIT -> SoundEffectConstants.CLICK
                    ClickTokens.Feedback.TICK -> SoundEffectConstants.NAVIGATION_RIGHT
                }
                am?.playSoundEffect(fx, 0.55f)
            }
        }

        if (vibrationStrength <= 0) return

        val vibrated = context?.let { ctx ->
            runCatching {
                val vib: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    ctx.getSystemService(Vibrator::class.java)
                }
                if (vib != null && vib.hasVibrator()) {
                    val effect = when (vibrationStrength) {
                        1 -> when (feedback) {
                            ClickTokens.Feedback.TICK -> VibrationEffect.createOneShot(6L, 45)
                            else -> VibrationEffect.createOneShot(10L, 70)
                        }
                        3 -> when (feedback) {
                            ClickTokens.Feedback.TICK -> VibrationEffect.createOneShot(14L, 140)
                            else -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                        }
                        else -> when (feedback) {
                            ClickTokens.Feedback.TICK -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                            else -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                        }
                    }
                    vib.vibrate(effect)
                    true
                } else false
            }.getOrDefault(false)
        } ?: false

        if (!vibrated && haptics != null) {
            when (feedback) {
                ClickTokens.Feedback.COMMIT, ClickTokens.Feedback.SNAP ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                ClickTokens.Feedback.TICK ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    fun perform(haptics: HapticFeedback, feedback: ClickTokens.Feedback, enabled: Boolean = true) {
        perform(null, haptics, feedback, if (enabled) 2 else 0, soundsEnabled = false)
    }

    fun playDtmf(digit: String, enabled: Boolean = true) {
        if (!enabled) return
        val tone = when (digit) {
            "0" -> ToneGenerator.TONE_DTMF_0
            "1" -> ToneGenerator.TONE_DTMF_1
            "2" -> ToneGenerator.TONE_DTMF_2
            "3" -> ToneGenerator.TONE_DTMF_3
            "4" -> ToneGenerator.TONE_DTMF_4
            "5" -> ToneGenerator.TONE_DTMF_5
            "6" -> ToneGenerator.TONE_DTMF_6
            "7" -> ToneGenerator.TONE_DTMF_7
            "8" -> ToneGenerator.TONE_DTMF_8
            "9" -> ToneGenerator.TONE_DTMF_9
            "*" -> ToneGenerator.TONE_DTMF_S
            "#" -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        runCatching {
            val tg = dtmfGenerator ?: ToneGenerator(AudioManager.STREAM_DTMF, 65).also { dtmfGenerator = it }
            tg.startTone(tone, 85)
            // Prevent native AudioTrack handle leak by releasing after 5s idle
            mainHandler.removeCallbacks(releaseRunnable)
            mainHandler.postDelayed(releaseRunnable, 5_000L)
        }
    }
}

enum class LiquidGlassMode(val key: String, val label: String) {
    OFF("off", "Off"),
    SUBTLE("subtle", "Subtle"),
    FULL("full", "Full");

    companion object {
        fun fromKey(key: String?): LiquidGlassMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FULL
    }
}

val LocalLiquidGlassMode = staticCompositionLocalOf { LiquidGlassMode.FULL }

@Immutable
data class XExtendedColors(
    val background: Color,
    val backgroundSecondary: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceRecessed: Color,
    val surfaceButton: Color,
    val surfaceButtonBorder: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val dangerRed: Color,
    val dangerRedSoft: Color,
    val glassRimTop: Color,
    val glassRimSide: Color,
    val glassCardFill: Color,
    val glassButtonFill: Color,
    val glassRecessedFill: Color,
    val glassVeil: Color,
    val glassBlurBg: Color,
    val activeNavPill: Color,
    val isDark: Boolean,
)

fun parseHexColorOrNull(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    val parsed = clean.toLongOrNull(16) ?: return null
    val argb = if (clean.length == 6) (0xFF000000L or parsed) else parsed
    return Color(argb.toInt())
}

private fun onAccentFor(accent: Color): Color {
    val lum = 0.299f * accent.red + 0.587f * accent.green + 0.114f * accent.blue
    return if (lum > 0.65f) Color(0xFF121212) else Color.White
}

fun buildClickPalette(dark: Boolean, accent: Color): XExtendedColors = if (dark) {
    XExtendedColors(
        background = Color(0xFF000000),
        backgroundSecondary = Color(0xFF060709),
        surface = Color(0xFF0F1115),
        surfaceElevated = Color(0xFF171A20),
        surfaceRecessed = Color(0xFF07090C),
        surfaceButton = Color(0xFF1E222B),
        surfaceButtonBorder = Color(0x26FFFFFF),
        hairline = Color(0x16FFFFFF),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFF8E95A2),
        textTertiary = Color(0xFF555C6B),
        accent = accent,
        accentSoft = accent.copy(alpha = 0.18f),
        onAccent = onAccentFor(accent),
        dangerRed = Color(0xFFFF3B30),
        dangerRedSoft = Color(0xFF361419),
        glassRimTop = Color(0x4AFFFFFF),
        glassRimSide = Color(0x16FFFFFF),
        glassCardFill = Color(0x9914181E),
        glassButtonFill = Color(0xB31E222B),
        glassRecessedFill = Color(0x800B0E13),
        glassVeil = Color(0x8814181E),
        glassBlurBg = Color(0xFF14181E),
        activeNavPill = Color(0x28FFFFFF),
        isDark = true,
    )
} else {
    XExtendedColors(
        background = Color(0xFFFAF6F2),
        backgroundSecondary = Color(0xFFF3ECE4),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFFFFFFF),
        surfaceRecessed = Color(0xFFEBE2D7),
        // High-contrast tactile button well so buttons NEVER blend into white cards in Light Mode!
        surfaceButton = Color(0xFFEFE6DC),
        surfaceButtonBorder = Color(0x26000000),
        hairline = Color(0x14000000),
        textPrimary = Color(0xFF121212),
        textSecondary = Color(0xFF6B635B),
        textTertiary = Color(0xFF9F958A),
        accent = accent,
        accentSoft = accent.copy(alpha = 0.16f),
        onAccent = onAccentFor(accent),
        dangerRed = Color(0xFFC62828),
        dangerRedSoft = Color(0xFFFEE2E2),
        glassRimTop = Color(0xE6FFFFFF),
        glassRimSide = Color(0x20000000),
        glassCardFill = Color(0xB8FFFFFF),
        glassButtonFill = Color(0xCCFFFFFF),
        glassRecessedFill = Color(0x99EFE6DC),
        glassVeil = Color(0x78F4F5F7),
        glassBlurBg = Color(0xFFF2F3F5),
        activeNavPill = Color(0xD9FFFFFF),
        isDark = false,
    )
}

val LocalXColors = staticCompositionLocalOf { buildClickPalette(dark = true, accent = Color(0xFFFF5500)) }

private fun resolveAppFont(fontMode: String, customFontPath: String?): FontFamily = when (fontMode) {
    "system" -> FontFamily.Default
    "custom" -> {
        val file = customFontPath?.let { File(it) }
        if (file != null && file.exists()) {
            runCatching { FontFamily(Typeface.createFromFile(file)) }.getOrDefault(GeistFamily)
        } else GeistFamily
    }
    else -> GeistFamily
}

private fun resolveAccent(context: Context, accentHex: String, monetEnabled: Boolean): Color {
    if (monetEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { return Color(context.getColor(android.R.color.system_accent1_500)) }
    }
    return parseHexColorOrNull(accentHex) ?: Color(0xFFFF5500)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun AsmodeusTheme(
    themeMode: String = "dark",
    accentHex: String = "#FF5500",
    monetEnabled: Boolean = false,
    fontMode: String = "geist",
    customFontPath: String? = null,
    fontScaleMultiplier: Float = 1.0f,
    hapticsEnabled: Boolean = true,
    vibrationStrength: Int = if (hapticsEnabled) 2 else 0,
    soundsEnabled: Boolean = true,
    dialpadTonesEnabled: Boolean = true,
    liquidGlassMode: String = "full",
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val dark = when (themeMode) {
        "light" -> false
        "system" -> isSystemInDarkTheme()
        else -> true
    }

    SideEffect {
        val window = context.findActivity()?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    val accent = remember(accentHex, monetEnabled) { resolveAccent(context, accentHex, monetEnabled) }
    val fontFamily = remember(fontMode, customFontPath) { resolveAppFont(fontMode, customFontPath) }
    val extended = remember(dark, accent) { buildClickPalette(dark, accent) }

    val typography = remember(fontFamily) {
        Typography(
            titleLarge = TextStyle(fontFamily = fontFamily, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
            titleMedium = TextStyle(fontFamily = fontFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
            bodyLarge = TextStyle(fontFamily = fontFamily, fontSize = 14.sp, fontWeight = FontWeight.Normal),
            bodyMedium = TextStyle(fontFamily = fontFamily, fontSize = 12.sp, fontWeight = FontWeight.Normal),
            labelMedium = TextStyle(fontFamily = fontFamily, fontSize = 11.sp, fontWeight = FontWeight.Medium),
            labelSmall = TextStyle(fontFamily = GeistMonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
        )
    }

    val m3 = if (dark) {
        darkColorScheme(
            primary = extended.accent,
            onPrimary = extended.onAccent,
            primaryContainer = extended.accentSoft,
            onPrimaryContainer = extended.textPrimary,
            secondary = extended.accent,
            onSecondary = extended.onAccent,
            background = extended.background,
            onBackground = extended.textPrimary,
            surface = extended.surface,
            onSurface = extended.textPrimary,
            surfaceVariant = extended.surfaceElevated,
            onSurfaceVariant = extended.textSecondary,
            outline = extended.hairline,
            error = extended.dangerRed,
        )
    } else {
        lightColorScheme(
            primary = extended.accent,
            onPrimary = extended.onAccent,
            primaryContainer = extended.accentSoft,
            onPrimaryContainer = extended.textPrimary,
            secondary = extended.accent,
            onSecondary = extended.onAccent,
            background = extended.background,
            onBackground = extended.textPrimary,
            surface = extended.surface,
            onSurface = extended.textPrimary,
            surfaceVariant = extended.surfaceRecessed,
            onSurfaceVariant = extended.textSecondary,
            outline = extended.hairline,
            error = extended.dangerRed,
        )
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, fontScaleMultiplier) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * fontScaleMultiplier.coerceIn(0.80f, 1.20f),
        )
    }

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalXColors provides extended,
        LocalLiquidGlassMode provides remember(liquidGlassMode) { LiquidGlassMode.fromKey(liquidGlassMode) },
        LocalHapticsEnabled provides (vibrationStrength > 0),
        LocalVibrationStrength provides vibrationStrength,
        LocalSoundsEnabled provides soundsEnabled,
        LocalDialpadTonesEnabled provides dialpadTonesEnabled,
        LocalAppFont provides fontFamily,
    ) {
        MaterialTheme(
            colorScheme = m3,
            typography = typography,
            content = content,
        )
    }
}
