package com.asmodeus.dialer.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Shape
import com.asmodeus.dialer.ui.theme.ClickFx
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.LiquidGlassMode
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalLiquidGlassMode
import com.asmodeus.dialer.ui.theme.LocalSoundsEnabled
import com.asmodeus.dialer.ui.theme.LocalVibrationStrength
import com.asmodeus.dialer.ui.theme.LocalXColors
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.material3.material3
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.BreakIterator

val LocalAppHazeState = compositionLocalOf<HazeState?> { null }

enum class GlassTier { NONE, SPECULAR, BLUR }
enum class GlassSurfaceRole { CARD, ELEVATED, BUTTON, RECESSED, ACCENT, DANGER }

@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    tier: GlassTier = GlassTier.SPECULAR,
    role: GlassSurfaceRole = GlassSurfaceRole.CARD,
    hazeState: HazeState? = LocalAppHazeState.current,
    blurRadius: Dp = 20.dp,
    noiseFactor: Float = 0.03f,
    borderWidth: Dp = 1.dp,
    overrideFill: Color = Color.Unspecified,
): Modifier {
    val colors = LocalXColors.current
    val mode = LocalLiquidGlassMode.current
    if (mode == LiquidGlassMode.OFF || tier == GlassTier.NONE) {
        val solidBg = when {
            overrideFill != Color.Unspecified -> overrideFill
            role == GlassSurfaceRole.ACCENT -> colors.accent
            role == GlassSurfaceRole.DANGER -> colors.dangerRed
            role == GlassSurfaceRole.RECESSED -> colors.surfaceRecessed
            role == GlassSurfaceRole.BUTTON -> if (colors.isDark) colors.surfaceButton else Color.White
            role == GlassSurfaceRole.ELEVATED -> colors.surfaceElevated
            else -> colors.surface
        }
        val solidBorder = when (role) {
            GlassSurfaceRole.ACCENT -> colors.accent.copy(alpha = 0.5f)
            GlassSurfaceRole.DANGER -> colors.dangerRed.copy(alpha = 0.5f)
            GlassSurfaceRole.BUTTON -> colors.surfaceButtonBorder
            else -> colors.glassRimSide
        }
        return this
            .clip(shape)
            .background(solidBg)
            .border(borderWidth, solidBorder, shape)
    }

    val isSubtle = mode == LiquidGlassMode.SUBTLE
    val alphaScale = if (isSubtle) 1.18f else 1.0f
    val useBlur = tier == GlassTier.BLUR && hazeState != null

    val fillColor = if (overrideFill != Color.Unspecified) {
        overrideFill
    } else when (role) {
        GlassSurfaceRole.ACCENT -> colors.accent.copy(
            alpha = ((if (useBlur) (if (colors.isDark) 0.52f else 0.58f) else (if (colors.isDark) 0.72f else 0.80f)) * alphaScale).coerceAtMost(0.96f)
        )
        GlassSurfaceRole.DANGER -> colors.dangerRed.copy(
            alpha = ((if (useBlur) 0.58f else 0.76f) * alphaScale).coerceAtMost(0.96f)
        )
        GlassSurfaceRole.ELEVATED -> if (useBlur) {
            colors.glassVeil.copy(alpha = (colors.glassVeil.alpha * alphaScale).coerceAtMost(0.92f))
        } else {
            colors.glassButtonFill.copy(alpha = (colors.glassButtonFill.alpha * alphaScale).coerceAtMost(0.96f))
        }
        GlassSurfaceRole.BUTTON -> if (useBlur) {
            (if (colors.isDark) Color(0x6614181E) else Color(0x78F4F5F7)).let { it.copy(alpha = (it.alpha * alphaScale).coerceAtMost(0.92f)) }
        } else {
            colors.glassButtonFill.copy(alpha = (colors.glassButtonFill.alpha * alphaScale).coerceAtMost(0.96f))
        }
        GlassSurfaceRole.RECESSED -> colors.glassRecessedFill.copy(
            alpha = (colors.glassRecessedFill.alpha * alphaScale).coerceAtMost(0.94f)
        )
        GlassSurfaceRole.CARD -> if (useBlur) {
            colors.glassVeil.copy(alpha = (colors.glassVeil.alpha * alphaScale).coerceAtMost(0.92f))
        } else {
            colors.glassCardFill.copy(alpha = (colors.glassCardFill.alpha * alphaScale).coerceAtMost(0.96f))
        }
    }

    val blurStyle = if (useBlur) {
        val targetBlur = if (isSubtle) blurRadius * 0.65f else blurRadius
        remember(colors.isDark, targetBlur, noiseFactor) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(targetBlur)
                noiseFactor(noiseFactor)
                backgroundColor(colors.glassBlurBg)
            }
        }
    } else null

    val topSheen = when (role) {
        GlassSurfaceRole.ACCENT, GlassSurfaceRole.DANGER -> Color.White.copy(alpha = if (colors.isDark) 0.22f else 0.28f)
        GlassSurfaceRole.RECESSED -> Color.Transparent
        else -> if (colors.isDark) Color(0x18FFFFFF) else Color(0x40FFFFFF)
    }

    val rimTop = when (role) {
        GlassSurfaceRole.ACCENT, GlassSurfaceRole.DANGER -> Color.White.copy(alpha = if (colors.isDark) 0.42f else 0.56f)
        GlassSurfaceRole.RECESSED -> colors.glassRimSide
        else -> colors.glassRimTop
    }
    val rimBottom = when (role) {
        GlassSurfaceRole.ACCENT, GlassSurfaceRole.DANGER -> Color.White.copy(alpha = 0.14f)
        else -> colors.glassRimSide
    }

    return this
        .clip(shape)
        .then(
            if (useBlur && blurStyle != null && hazeState != null) {
                Modifier.hazeBlur(input = HazeInput.Sources(hazeState), style = blurStyle)
            } else Modifier
        )
        .background(fillColor)
        .then(
            if (topSheen != Color.Transparent) {
                Modifier.background(
                    Brush.verticalGradient(listOf(topSheen, Color.Transparent))
                )
            } else Modifier
        )
        .border(borderWidth, Brush.verticalGradient(listOf(rimTop, rimBottom)), shape)
}

@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalXColors.current
    val mode = LocalLiquidGlassMode.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        if (mode != LiquidGlassMode.OFF && !colors.isDark) {
            val accentAlpha = when {
                mode == LiquidGlassMode.SUBTLE -> if (colors.isDark) 0.10f else 0.08f
                colors.isDark -> 0.18f
                else -> 0.14f
            }
            val coolAlpha = when {
                mode == LiquidGlassMode.SUBTLE -> if (colors.isDark) 0.08f else 0.06f
                colors.isDark -> 0.14f
                else -> 0.10f
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.accent.copy(alpha = accentAlpha), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.08f),
                        radius = w * 0.92f,
                    ),
                    radius = w * 0.92f,
                    center = Offset(w * 0.88f, h * 0.08f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (colors.isDark) Color(0xFF4F7CFF) else Color(0xFFD9C7B5)).copy(alpha = coolAlpha),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.10f, h * 0.86f),
                        radius = w * 0.85f,
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.10f, h * 0.86f),
                )
            }
        }
        content()
    }
}

/**
 * Byte-budgeted LruCache (maxMemory / 16) with inSampleSize downsampling at target px
 * so contact photos NEVER bloat native heap or stutter scrolling.
 */
object ContactPhotoCache {
    fun computeMaxCacheBytes(maxMemoryBytes: Long = Runtime.getRuntime().maxMemory()): Int =
        (maxMemoryBytes / 16L).toInt().coerceIn(4 * 1024 * 1024, 24 * 1024 * 1024)

    private val cache by lazy {
        object : LruCache<String, ImageBitmap>(computeMaxCacheBytes()) {
            override fun sizeOf(key: String, value: ImageBitmap): Int =
                (value.width * value.height * 4).coerceAtLeast(1024)
        }
    }

    fun get(key: String): ImageBitmap? = cache.get(key)
    fun currentSizeBytes(): Int = cache.size()
    fun maxSizeBytes(): Int = computeMaxCacheBytes()
    fun evictAll() = cache.evictAll()

    internal fun computeInSampleSize(srcW: Int, srcH: Int, reqPx: Int): Int {
        if (reqPx <= 0 || srcW <= 0 || srcH <= 0) return 1
        var inSample = 1
        while ((srcW / (inSample * 2)) >= reqPx && (srcH / (inSample * 2)) >= reqPx) {
            inSample *= 2
        }
        return inSample
    }

    suspend fun load(context: Context, uriString: String, targetPx: Int): ImageBitmap? {
        val bucket = if (targetPx <= 160) 144 else 384
        val cacheKey = "$uriString@$bucket"
        cache.get(cacheKey)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, bucket)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream, null, decodeOpts) ?: return@use null
                    val img = bmp.asImageBitmap()
                    cache.put(cacheKey, img)
                    img
                }
            }.getOrNull()
        }
    }
}

/**
 * Grapheme-safe initial extractor so emoji & RTL Arabic contact names never split surrogate pairs.
 */
fun extractInitials(name: String, maxChars: Int = 1): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return "?"
    val it = BreakIterator.getCharacterInstance()
    it.setText(trimmed)
    val sb = StringBuilder()
    var start = it.first()
    var end = it.next()
    var count = 0
    while (end != BreakIterator.DONE && count < maxChars) {
        val cluster = trimmed.substring(start, end)
        if (cluster.isNotBlank()) {
            sb.append(cluster.uppercase())
            count++
        }
        start = end
        end = it.next()
    }
    return sb.toString().ifEmpty { "?" }
}

@Composable
fun ContactAvatar(
    name: String,
    photoUri: String?,
    size: Dp,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    isMissed: Boolean = false,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { size.roundToPx() }
    val bucket = if (targetPx <= 160) 144 else 384
    val cacheKey = photoUri?.let { "$it@$bucket" }
    var bitmap by remember(cacheKey) { mutableStateOf(cacheKey?.let { ContactPhotoCache.get(it) }) }

    LaunchedEffect(cacheKey) {
        if (photoUri != null && bitmap == null) {
            bitmap = ContactPhotoCache.load(context, photoUri, targetPx)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (isMissed) colors.dangerRedSoft else colors.accentSoft)
            .border(1.dp, if (isMissed) colors.dangerRed.copy(alpha = 0.28f) else colors.accent.copy(alpha = 0.24f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val img = bitmap
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val initials = remember(name, size) { extractInitials(name, if (size >= 72.dp) 2 else 1) }
            Text(
                text = initials,
                fontFamily = font,
                color = if (isMissed) colors.dangerRed else colors.accent,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
            )
        }
    }
}

enum class TactileCardVariant { Standard, Hero, Recessed }

/**
 * Ultra-fast zero-jank TactileListCard for scrolling LazyColumn items.
 */
@Composable
fun TactileListCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = ClickTokens.Radius.card,
    contentPadding: Dp = 13.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val vibStrength = LocalVibrationStrength.current
    val soundsOn = LocalSoundsEnabled.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Box(
        modifier = modifier
            .liquidGlass(
                shape = shape,
                tier = GlassTier.SPECULAR,
                role = GlassSurfaceRole.CARD,
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) {
                        ClickFx.perform(context, haptics, ClickTokens.Feedback.COMMIT, vibStrength, soundsOn)
                        onClick()
                    }
                } else Modifier
            )
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Zero-jank lightweight circular glass button for inside LazyColumn rows
 * (no idle animateFloatAsState / collectIsPressedAsState per scrolling row!).
 */
@Composable
fun TactileListIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    variant: TactileFabVariant = TactileFabVariant.Accent,
    contentDescription: String? = null,
    icon: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val vibStrength = LocalVibrationStrength.current
    val soundsOn = LocalSoundsEnabled.current
    val role = when (variant) {
        TactileFabVariant.Accent -> GlassSurfaceRole.ACCENT
        TactileFabVariant.Surface -> GlassSurfaceRole.BUTTON
        TactileFabVariant.Danger -> GlassSurfaceRole.DANGER
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = ClickTokens.Component.minTarget, minHeight = ClickTokens.Component.minTarget)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
            ) {
                ClickFx.perform(context, haptics, ClickTokens.Feedback.COMMIT, vibStrength, soundsOn)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .liquidGlass(
                    shape = CircleShape,
                    tier = GlassTier.SPECULAR,
                    role = role,
                ),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
    }
}

@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    variant: TactileCardVariant = TactileCardVariant.Standard,
    cornerRadius: Dp = when (variant) {
        TactileCardVariant.Hero -> ClickTokens.Radius.hero
        TactileCardVariant.Standard -> ClickTokens.Radius.card
        TactileCardVariant.Recessed -> ClickTokens.Radius.compact
    },
    backgroundColor: Color = Color.Unspecified,
    contentPadding: Dp = ClickTokens.Space.cardInner,
    useBlur: Boolean = (variant == TactileCardVariant.Hero),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalXColors.current
    val glassMode = LocalLiquidGlassMode.current
    val hazeState = LocalAppHazeState.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val vibStrength = LocalVibrationStrength.current
    val soundsOn = LocalSoundsEnabled.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val role = when (variant) {
        TactileCardVariant.Recessed -> GlassSurfaceRole.RECESSED
        TactileCardVariant.Hero -> GlassSurfaceRole.ELEVATED
        TactileCardVariant.Standard -> GlassSurfaceRole.CARD
    }
    val tier = when {
        glassMode == LiquidGlassMode.OFF -> GlassTier.NONE
        useBlur && hazeState != null -> GlassTier.BLUR
        else -> GlassTier.SPECULAR
    }
    val elevation = when {
        glassMode != LiquidGlassMode.OFF -> 0.dp
        variant == TactileCardVariant.Recessed -> 0.dp
        colors.isDark -> 3.dp
        else -> 5.dp
    }
    val shadowSpot = Color.Black.copy(alpha = if (colors.isDark) 0.40f else 0.10f)

    Box(
        modifier = modifier
            .then(
                if (elevation > 0.dp) {
                    Modifier.shadow(elevation, shape, clip = false, ambientColor = shadowSpot, spotColor = shadowSpot)
                } else Modifier
            )
            .liquidGlass(
                shape = shape,
                tier = tier,
                role = role,
                hazeState = hazeState,
                overrideFill = backgroundColor,
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) {
                        ClickFx.perform(context, haptics, ClickTokens.Feedback.COMMIT, vibStrength, soundsOn)
                        onClick()
                    }
                } else Modifier
            )
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun Modifier.tactileClickable(
    enabled: Boolean = true,
    feedback: ClickTokens.Feedback = ClickTokens.Feedback.COMMIT,
    onClick: () -> Unit,
): Modifier {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val vibStrength = LocalVibrationStrength.current
    val soundsOn = LocalSoundsEnabled.current
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) ClickTokens.Motion.PRESS_SCALE else 1f,
        animationSpec = ClickTokens.Motion.crispSpring,
        label = "tactileScale",
    )
    return this
        .scale(scale)
        .clickable(
            interactionSource = interactions,
            indication = null,
            enabled = enabled,
            role = Role.Button,
        ) {
            ClickFx.perform(context, haptics, feedback, vibStrength, soundsOn)
            onClick()
        }
}

enum class TactileFabVariant { Accent, Surface, Danger }

/**
 * Click TactileFab:
 * - Accent variant uses refractive Accented Haze 2.2.0 Liquid Glass when HazeState is active!
 * - Surface variant uses high-contrast colors.surfaceButton + border in Light Mode!
 */
@Composable
fun TactileFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = ClickTokens.Component.fabSize,
    variant: TactileFabVariant = TactileFabVariant.Accent,
    contentDescription: String? = null,
    enabled: Boolean = true,
    useLiquidGlass: Boolean = false,
    icon: @Composable () -> Unit,
) {
    val colors = LocalXColors.current
    val hazeState = LocalAppHazeState.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val vibStrength = LocalVibrationStrength.current
    val soundsOn = LocalSoundsEnabled.current

    val role = when (variant) {
        TactileFabVariant.Accent -> if (enabled) GlassSurfaceRole.ACCENT else GlassSurfaceRole.RECESSED
        TactileFabVariant.Surface -> GlassSurfaceRole.BUTTON
        TactileFabVariant.Danger -> GlassSurfaceRole.DANGER
    }
    val tier = if (useLiquidGlass && enabled && hazeState != null) GlassTier.BLUR else GlassTier.SPECULAR

    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) ClickTokens.Motion.PRESS_SCALE else 1f,
        animationSpec = ClickTokens.Motion.crispSpring,
        label = "tactileFabScale",
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = ClickTokens.Component.minTarget, minHeight = ClickTokens.Component.minTarget)
            .clickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription,
            ) {
                ClickFx.perform(context, haptics, ClickTokens.Feedback.COMMIT, vibStrength, soundsOn)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .scale(scale)
                .liquidGlass(
                    shape = CircleShape,
                    tier = tier,
                    role = role,
                    hazeState = hazeState,
                    blurRadius = 10.dp,
                    noiseFactor = 0.02f,
                ),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
    }
}

@Composable
fun TactileSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val vibStrength = LocalVibrationStrength.current
    val soundsOn = LocalSoundsEnabled.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent.copy(alpha = 0.82f) else colors.glassRecessedFill,
        label = "switchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = androidx.compose.animation.core.spring(stiffness = 450f, dampingRatio = 0.85f),
        label = "switchThumb",
    )

    Box(
        modifier = modifier
            .width(52.dp)
            .height(30.dp)
            .liquidGlass(
                shape = CircleShape,
                tier = GlassTier.SPECULAR,
                role = if (checked) GlassSurfaceRole.ACCENT else GlassSurfaceRole.RECESSED,
                overrideFill = trackColor,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
            ) {
                ClickFx.perform(context, haptics, ClickTokens.Feedback.SNAP, vibStrength, soundsOn)
                onCheckedChange(!checked)
            }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFEAECEF))))
                .border(0.75.dp, Color.White.copy(alpha = 0.8f), CircleShape),
        )
    }
}

@Composable
fun ButtonInButton(
    text: String,
    onClick: () -> Unit,
    innerGlyph: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    outerColor: Color = Color.Unspecified,
    discColor: Color = Color.Unspecified,
    textColor: Color = Color.Unspecified,
    enabled: Boolean = true,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val vibStrength = LocalVibrationStrength.current
    val soundsOn = LocalSoundsEnabled.current
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }

    val resolvedDisc = if (discColor != Color.Unspecified) discColor else colors.accent
    val resolvedText = if (textColor != Color.Unspecified) textColor else colors.textPrimary
    val pillShape = remember { RoundedCornerShape(ClickTokens.Radius.pill) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ClickTokens.Component.buttonHeight)
            .scale(scale.value)
            .liquidGlass(
                shape = pillShape,
                tier = GlassTier.SPECULAR,
                role = GlassSurfaceRole.BUTTON,
                overrideFill = outerColor,
            )
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        scope.launch { scale.animateTo(ClickTokens.Motion.PRESS_SCALE, ClickTokens.Motion.crispSpring) }
                        val released = tryAwaitRelease()
                        scope.launch { scale.animateTo(1f, ClickTokens.Motion.bouncySpring) }
                        if (released) {
                            ClickFx.perform(context, haptics, ClickTokens.Feedback.COMMIT, vibStrength, soundsOn)
                            onClick()
                        }
                    }
                )
            }
            .padding(horizontal = ClickTokens.Component.innerDiscMargin),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(ClickTokens.Component.innerDiscSize)
                .clip(CircleShape)
                .background(resolvedDisc),
            contentAlignment = Alignment.Center,
        ) {
            innerGlyph()
        }
        Text(
            text = text,
            fontFamily = font,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = resolvedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = 52.dp, end = 16.dp),
        )
    }
}

@Composable
fun DialerHeader(
    title: String,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    blurSourceState: HazeState? = null,
    extraAction: (@Composable () -> Unit)? = null,
    bottomContent: (@Composable () -> Unit)? = null,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val glassMode = LocalLiquidGlassMode.current
    val useBlur = blurSourceState != null && glassMode != LiquidGlassMode.OFF
    val headerBlurStyle = if (useBlur) {
        val r = if (glassMode == LiquidGlassMode.SUBTLE) 13.dp else 20.dp
        remember(colors.isDark, r) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(r)
                noiseFactor(0.03f)
                backgroundColor(colors.glassBlurBg)
            }
        }
    } else null
    val headerVeil = when {
        !useBlur -> colors.background
        glassMode == LiquidGlassMode.SUBTLE -> colors.glassVeil.copy(alpha = (colors.glassVeil.alpha * 1.18f).coerceAtMost(0.92f))
        else -> colors.glassVeil
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (useBlur && blurSourceState != null && headerBlurStyle != null) {
                    Modifier.hazeBlur(input = HazeInput.Sources(blurSourceState), style = headerBlurStyle)
                } else Modifier
            )
            .background(headerVeil),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = ClickTokens.Space.screenPad, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    fontFamily = font,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    letterSpacing = (-0.4).sp,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(start = 2.dp),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    extraAction?.invoke()
                    TactileFab(
                        onClick = onToggleTheme,
                        size = 40.dp,
                        variant = TactileFabVariant.Surface,
                        contentDescription = "Toggle theme",
                    ) {
                        Icon(
                            imageVector = if (colors.isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    TactileFab(
                        onClick = onOpenSettings,
                        size = 40.dp,
                        variant = TactileFabVariant.Surface,
                        contentDescription = "Settings",
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        bottomContent?.invoke()
        if (blurSourceState != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(if (colors.isDark) Color(0x1FFFFFFF) else Color(0x14000000)),
            )
        }
    }
}

private val LED_GLYPHS: Map<Char, List<Int>> = mapOf(
    '0' to listOf(0b01110, 0b10001, 0b10011, 0b10101, 0b11001, 0b10001, 0b01110),
    '1' to listOf(0b00100, 0b01100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110),
    '2' to listOf(0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111),
    '3' to listOf(0b11110, 0b00001, 0b00001, 0b01110, 0b00001, 0b00001, 0b11110),
    '4' to listOf(0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010),
    '5' to listOf(0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110),
    '6' to listOf(0b01110, 0b10000, 0b11110, 0b10001, 0b10001, 0b10001, 0b01110),
    '7' to listOf(0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000),
    '8' to listOf(0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110),
    '9' to listOf(0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00010, 0b01100),
    ':' to listOf(0b00000, 0b00100, 0b00100, 0b00000, 0b00100, 0b00100, 0b00000),
)

@Composable
fun DotMatrixTimer(
    text: String,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
    dotSize: Dp = 4.dp,
    dotGap: Dp = 2.dp,
) {
    val chars = text.toList()
    val colsPerChar = 5
    val totalCols = chars.size * (colsPerChar + 1) - 1
    val widthDp = (dotSize + dotGap) * totalCols
    val heightDp = (dotSize + dotGap) * 7

    Canvas(modifier = modifier.size(width = widthDp, height = heightDp)) {
        val step = (dotSize + dotGap).toPx()
        val radius = dotSize.toPx() / 2f
        chars.forEachIndexed { idx, ch ->
            val rows = LED_GLYPHS[ch] ?: LED_GLYPHS['0']!!
            val baseCol = idx * (colsPerChar + 1)
            for (r in 0 until 7) {
                val mask = rows[r]
                for (c in 0 until colsPerChar) {
                    val lit = ((mask shr (4 - c)) and 1) == 1
                    val cx = (baseCol + c) * step + radius
                    val cy = r * step + radius
                    drawCircle(
                        color = if (lit) activeColor else inactiveColor,
                        radius = radius,
                        center = Offset(cx, cy),
                    )
                }
            }
        }
    }
}
