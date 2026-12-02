package com.example.ui.components

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.model.FocusMode
import com.example.model.LauncherConfig
import com.example.model.LockNotificationStyle
import com.example.model.LockScreenNotification
import com.example.model.LockWallpaperPreset
import com.example.model.WallpaperPreset
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private object LockDepthMaskLruCache {
    private val cache = LruCache<String, ImageBitmap>(4)

    fun key(resId: Int?, filePath: String?, preset: LockWallpaperPreset): String =
        "${resId ?: 0}|${filePath.orEmpty()}|${preset.name}"

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bmp: ImageBitmap) {
        cache.put(key, bmp)
    }
}

fun warmLockDepthCutoutCache(context: Context, config: LauncherConfig) {
    if (!config.lockDepthEffect) return
    val (resId, filePath) = resolveLockWallpaperSource(config)
    val preset = config.lockWallpaperPreset
    val cacheKey = LockDepthMaskLruCache.key(resId, filePath, preset)
    if (LockDepthMaskLruCache.get(cacheKey) != null) return
    buildDepthForegroundCutout(
        context = context,
        resId = resId,
        filePath = filePath,
        preset = preset
    )?.let { LockDepthMaskLruCache.put(cacheKey, it) }
}

/**
 * Resolves the drawable resource or custom file path for the configured lock-screen wallpaper.
 */
fun resolveLockWallpaperSource(config: LauncherConfig): Pair<Int?, String?> {
    return when (config.lockWallpaperPreset) {
        LockWallpaperPreset.CREATION_HANDS -> R.drawable.img_lock_creation_hands to null
        LockWallpaperPreset.ANGEL_ASCENSION -> R.drawable.img_lock_angel_ascension to null
        LockWallpaperPreset.MATCH_HOME -> {
            if (config.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO) {
                null to config.customWallpaperPath
            } else {
                val res = when (config.wallpaperPreset) {
                    WallpaperPreset.SEPIA_RENAISSANCE -> R.drawable.img_wallpaper_sepia_renaissance
                    WallpaperPreset.CRIMSON_VELVET -> R.drawable.img_wallpaper_crimson_velvet
                    WallpaperPreset.OCHRE_FRESCO -> R.drawable.img_wallpaper_ochre_fresco
                    WallpaperPreset.AURORA_GLASS -> R.drawable.img_wallpaper_aurora_glass
                    WallpaperPreset.OBSIDIAN_PRISM -> R.drawable.img_wallpaper_obsidian_prism
                    WallpaperPreset.SOLAR_SILK -> R.drawable.img_wallpaper_solar_silk
                    WallpaperPreset.CUSTOM_PHOTO -> R.drawable.img_lock_creation_hands
                }
                res to null
            }
        }
        LockWallpaperPreset.AURORA_GLASS -> R.drawable.img_wallpaper_aurora_glass to null
        LockWallpaperPreset.OBSIDIAN_PRISM -> R.drawable.img_wallpaper_obsidian_prism to null
        LockWallpaperPreset.SEPIA_RENAISSANCE -> R.drawable.img_wallpaper_sepia_renaissance to null
        LockWallpaperPreset.CRIMSON_VELVET -> R.drawable.img_wallpaper_crimson_velvet to null
        LockWallpaperPreset.OCHRE_FRESCO -> R.drawable.img_wallpaper_ochre_fresco to null
        LockWallpaperPreset.CUSTOM_PHOTO -> {
            if (!config.customLockWallpaperPath.isNullOrBlank()) null to config.customLockWallpaperPath
            else R.drawable.img_lock_creation_hands to null
        }
    }
}

/**
 * Computes and caches an alpha-masked foreground cutout bitmap on Dispatchers.Default so
 * foreground subjects (like the Creation hands or angel wings) naturally overlap the lower
 * 20%-25% of the giant stretched Liquid Glass clock digits.
 */
@Composable
fun rememberLockDepthCutoutBitmap(
    config: LauncherConfig,
    enabled: Boolean
): ImageBitmap? {
    val context = LocalContext.current
    val (resId, filePath) = remember(
        config.lockWallpaperPreset,
        config.customLockWallpaperPath,
        config.wallpaperPreset,
        config.customWallpaperPath
    ) {
        resolveLockWallpaperSource(config)
    }
    val preset = config.lockWallpaperPreset
    val cacheKey = remember(resId, filePath, preset) {
        LockDepthMaskLruCache.key(resId, filePath, preset)
    }
    val preCached = remember(enabled, cacheKey) {
        if (enabled) LockDepthMaskLruCache.get(cacheKey) else null
    }

    val cutout by produceState<ImageBitmap?>(
        initialValue = preCached,
        key1 = enabled,
        key2 = cacheKey
    ) {
        value = if (!enabled) {
            null
        } else {
            LockDepthMaskLruCache.get(cacheKey) ?: withContext(Dispatchers.Default) {
                buildDepthForegroundCutout(
                    context = context,
                    resId = resId,
                    filePath = filePath,
                    preset = preset
                )?.also { LockDepthMaskLruCache.put(cacheKey, it) }
            }
        }
    }
    return cutout
}

private fun buildDepthForegroundCutout(
    context: Context,
    resId: Int?,
    filePath: String?,
    preset: LockWallpaperPreset
): ImageBitmap? {
    if (preset == LockWallpaperPreset.CREATION_HANDS) {
        return runCatching {
            val decodeOpts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(
                context.resources,
                R.drawable.img_lock_creation_hands_fg,
                decodeOpts
            )?.asImageBitmap()
        }.getOrNull()
    }
    val isAngelPreset = preset == LockWallpaperPreset.ANGEL_ASCENSION
    return runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        when {
            !filePath.isNullOrBlank() && File(filePath).exists() -> BitmapFactory.decodeFile(filePath, opts)
            resId != null -> BitmapFactory.decodeResource(context.resources, resId, opts)
            else -> return null
        }
        val maxEdge = 420
        var sample = 1
        while (opts.outWidth / (sample * 2) >= maxEdge || opts.outHeight / (sample * 2) >= maxEdge) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = when {
            !filePath.isNullOrBlank() && File(filePath).exists() -> BitmapFactory.decodeFile(filePath, decodeOpts)
            resId != null -> BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
            else -> null
        } ?: return null

        val w = raw.width
        val h = raw.height
        if (w < 32 || h < 32) {
            raw.recycle()
            return null
        }
        val pixels = IntArray(w * h)
        raw.getPixels(pixels, 0, w, 0, 0, w, h)
        raw.recycle()

        val alphaMask = FloatArray(w * h)
        val bandTop = if (isAngelPreset) 0.22f else 0.34f
        val bandBottom = 0.62f

        for (y in 0 until h) {
            val ny = y.toFloat() / h.toFloat()
            if (ny < bandTop || ny > bandBottom) continue
            val bandEnvelope = when {
                ny < bandTop + 0.05f -> ((ny - bandTop) / 0.05f).coerceIn(0f, 1f)
                ny > bandBottom - 0.06f -> ((bandBottom - ny) / 0.06f).coerceIn(0f, 1f)
                else -> 1f
            }

            for (x in 0 until w) {
                val c = pixels[y * w + x]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                val maxCh = max(r, max(g, b))
                val minCh = min(r, min(g, b))
                val chroma = (maxCh - minCh) / 255f

                val fgScore = if (isAngelPreset) {
                    // Sunlit background sky beams are bright pale cream/blue; angel wings, arm, head
                    // and shaded clouds have richer golden/amber contrast or deeper shadows.
                    val warmth = ((r - b).coerceAtLeast(0) / 255f)
                    val darkWing = ((0.64f - lum) / 0.28f).coerceIn(0f, 1f)
                    val goldenFeather = if (lum < 0.78f && warmth > 0.08f && ny > 0.28f) {
                        ((warmth - 0.08f) * 4.5f).coerceIn(0f, 1f)
                    } else 0f
                    max(darkWing, goldenFeather * 0.92f)
                } else {
                    // For wave/editorial backgrounds: darker wave foregrounds or high-chroma foreground edges
                    val darkWave = ((0.46f - lum) / 0.24f).coerceIn(0f, 1f)
                    val lowerSaliency = if (ny > 0.42f && chroma > 0.22f && lum < 0.68f) 0.75f else 0f
                    max(darkWave, lowerSaliency)
                }
                alphaMask[y * w + x] = (fgScore * bandEnvelope).coerceIn(0f, 1f)
            }
        }

        // Fast 3x3 feather pass on active band so edges look silky smooth
        val yStart = (bandTop * h).toInt().coerceIn(1, h - 2)
        val yEnd = (bandBottom * h).toInt().coerceIn(yStart + 1, h - 1)
        val smoothed = FloatArray(w * h)
        for (y in yStart until yEnd) {
            val rowOff = y * w
            for (x in 1 until w - 1) {
                val sum =
                    alphaMask[rowOff - w + x - 1] + alphaMask[rowOff - w + x] + alphaMask[rowOff - w + x + 1] +
                    alphaMask[rowOff + x - 1] + alphaMask[rowOff + x] * 2f + alphaMask[rowOff + x + 1] +
                    alphaMask[rowOff + w + x - 1] + alphaMask[rowOff + w + x] + alphaMask[rowOff + w + x + 1]
                smoothed[rowOff + x] = (sum / 10f).coerceIn(0f, 1f)
            }
        }

        for (i in pixels.indices) {
            val a = (smoothed[i] * 255f).roundToInt().coerceIn(0, 255)
            pixels[i] = (a shl 24) or (pixels[i] and 0x00FFFFFF)
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        out.asImageBitmap()
    }.getOrNull()
}

/**
 * Giant condensed vertically-stretched iOS 26 Liquid Glass clock with diagonal specular refraction,
 * circular glass colon dots, and optional resize frame + drag handle in Customize Mode.
 */
@Composable
fun LiquidGlassLockClock(
    dateText: String,
    timeText: String,
    clockScale: Float,
    tintColor: Color,
    showTopWidget: Boolean,
    topBadgeText: String,
    isSecured: Boolean = false,
    isCustomizing: Boolean,
    onClockScaleChange: (Float) -> Unit,
    onDateWidgetClick: (() -> Unit)? = null,
    targetClockHeightDp: androidx.compose.ui.unit.Dp? = null,
    modifier: Modifier = Modifier
) {
    val safeScale = clockScale.coerceIn(1.00f, 2.10f)
    val animatedScale by animateFloatAsState(
        targetValue = safeScale,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "lockClockScale"
    )
    val density = LocalDensity.current

    val parts = remember(timeText) {
        val idx = timeText.indexOf(':')
        if (idx in 1 until timeText.lastIndex) {
            timeText.substring(0, idx) to timeText.substring(idx + 1)
        } else {
            timeText to ""
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isSecured && !isCustomizing) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Locked",
                tint = Color.White.copy(alpha = 0.86f),
                modifier = Modifier
                    .padding(bottom = 3.dp)
                    .size(14.dp)
            )
        }

        val dateShadow = remember {
            androidx.compose.ui.graphics.Shadow(
                color = Color.Black.copy(alpha = 0.36f),
                offset = Offset(0f, 2f),
                blurRadius = 6f
            )
        }

        if (showTopWidget) {
            val topCapsuleMod = Modifier
                .then(
                    if (isCustomizing) {
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.2.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    } else {
                        Modifier
                    }
                )
                .clickable(enabled = onDateWidgetClick != null) { onDateWidgetClick?.invoke() }
                .padding(horizontal = 14.dp, vertical = 4.dp)

            Row(
                modifier = topCapsuleMod,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = dateText,
                    style = TextStyle(
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = Color.White.copy(alpha = 0.96f),
                        shadow = dateShadow
                    )
                )
                if (topBadgeText.isNotBlank()) {
                    Text(
                        text = "• $topBadgeText",
                        style = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                            color = Color.White.copy(alpha = 0.90f),
                            shadow = dateShadow
                        )
                    )
                }
            }
        } else {
            Text(
                text = dateText,
                style = TextStyle(
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    color = Color.White.copy(alpha = 0.96f),
                    shadow = dateShadow
                ),
                modifier = Modifier.clickable(enabled = onDateWidgetClick != null) {
                    onDateWidgetClick?.invoke()
                }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        val baseHeightDp = targetClockHeightDp ?: (142f * animatedScale).dp
        val clockBoxModifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .height(baseHeightDp)
            .then(
                if (isCustomizing) {
                    Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .border(
                            width = 1.6.dp,
                            color = Color.White.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(24.dp)
                        )
                } else {
                    Modifier
                }
            )

        Box(
            modifier = clockBoxModifier,
            contentAlignment = Alignment.Center
        ) {
            val digitBaseStyle = remember(tintColor) {
                TextStyle(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 148.sp,
                    lineHeight = 148.sp,
                    letterSpacing = (-6).sp
                )
            }

            // Diagonal iOS 26 Liquid Glass refractive sheen + translucent body
            val glassFillBrush = remember(tintColor) {
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = 0.36f),
                        0.28f to tintColor.copy(alpha = 0.16f),
                        0.43f to Color.White.copy(alpha = 0.72f),
                        0.50f to Color.White.copy(alpha = 0.24f),
                        0.72f to tintColor.copy(alpha = 0.14f),
                        1.00f to Color.White.copy(alpha = 0.38f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(260f, 380f)
                )
            }

            val glassStrokeBrush = remember(tintColor) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        tintColor.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.92f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(240f, 360f)
                )
            }

            val strokePx = with(density) { 1.35.dp.toPx() }
            val verticalStretch = if (targetClockHeightDp != null) {
                (targetClockHeightDp.value / 138f).coerceIn(1.0f, 2.55f)
            } else {
                animatedScale
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                LiquidGlassDigitGroup(
                    text = parts.first,
                    scaleXVal = 0.62f,
                    scaleYVal = verticalStretch,
                    baseStyle = digitBaseStyle,
                    fillBrush = glassFillBrush,
                    strokeBrush = glassStrokeBrush,
                    strokePx = strokePx
                )
                if (parts.second.isNotEmpty()) {
                    CircularLiquidGlassColon(
                        tintColor = tintColor,
                        totalHeightDp = baseHeightDp,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    LiquidGlassDigitGroup(
                        text = parts.second,
                        scaleXVal = 0.62f,
                        scaleYVal = verticalStretch,
                        baseStyle = digitBaseStyle,
                        fillBrush = glassFillBrush,
                        strokeBrush = glassStrokeBrush,
                        strokePx = strokePx
                    )
                }
            }

            // Customize mode bottom-right curved drag handle
            if (isCustomizing) {
                var liveScale by remember(clockScale) { mutableFloatStateOf(clockScale) }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(48.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                liveScale = (liveScale + dragAmount.y / 200f).coerceIn(1.00f, 2.10f)
                                onClockScaleChange(liveScale)
                            }
                        }
                        .testTag("lock_clock_stretch_handle"),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Canvas(
                        modifier = Modifier
                            .padding(end = 6.dp, bottom = 6.dp)
                            .size(24.dp)
                    ) {
                        drawArc(
                            color = Color.White.copy(alpha = 0.92f),
                            startAngle = 8f,
                            sweepAngle = 74f,
                            useCenter = false,
                            style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round),
                            size = Size(size.width, size.height)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassDigitGroup(
    text: String,
    scaleXVal: Float,
    scaleYVal: Float,
    baseStyle: TextStyle,
    fillBrush: Brush,
    strokeBrush: Brush,
    strokePx: Float
) {
    Box(
        modifier = Modifier.graphicsLayer {
            scaleX = scaleXVal
            scaleY = scaleYVal
        },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            style = baseStyle.copy(color = Color.Black.copy(alpha = 0.22f)),
            modifier = Modifier.offset(y = 2.dp)
        )
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            style = baseStyle.copy(brush = fillBrush)
        )
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            style = baseStyle.copy(
                brush = strokeBrush,
                drawStyle = Stroke(
                    width = strokePx,
                    join = StrokeJoin.Round
                )
            )
        )
    }
}

@Composable
private fun CircularLiquidGlassColon(
    tintColor: Color,
    totalHeightDp: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val fillColors = remember(tintColor) {
        listOf(
            Color.White.copy(alpha = 0.78f),
            tintColor.copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.42f)
        )
    }
    val strokeColors = remember {
        listOf(
            Color.White.copy(alpha = 0.96f),
            Color.White.copy(alpha = 0.42f)
        )
    }
    Box(
        modifier = modifier
            .width(16.dp)
            .height(totalHeightDp * 0.72f)
            .drawWithCache {
                val radius = 6.2.dp.toPx().coerceAtMost(size.width * 0.42f)
                val cx = size.width / 2f
                val topCy = size.height * 0.34f
                val botCy = size.height * 0.66f
                val shadowOffset = 1.5.dp.toPx()
                val strokeStyle = Stroke(width = 1.25.dp.toPx())
                val shadowColor = Color.Black.copy(alpha = 0.22f)
                val dots = listOf(topCy, botCy).map { cy ->
                    val start = Offset(cx - radius, cy - radius)
                    val end = Offset(cx + radius, cy + radius)
                    Triple(
                        cy,
                        Brush.linearGradient(colors = fillColors, start = start, end = end),
                        Brush.linearGradient(colors = strokeColors, start = start, end = end)
                    )
                }
                onDrawBehind {
                    dots.forEach { (cy, fillBrush, strokeBrush) ->
                        drawCircle(
                            color = shadowColor,
                            radius = radius,
                            center = Offset(cx, cy + shadowOffset)
                        )
                        drawCircle(
                            brush = fillBrush,
                            radius = radius,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            brush = strokeBrush,
                            radius = radius,
                            center = Offset(cx, cy),
                            style = strokeStyle
                        )
                    }
                }
            }
    )
}

/**
 * Optional circular glass telemetry rings shown only when enabled by the user in Customize mode.
 */
@Composable
fun LockScreenComplicationsRow(
    batteryPercent: Int,
    isCharging: Boolean,
    storageUsedGb: Float,
    storageTotalGb: Float,
    isCustomizing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dateBadge = remember { SimpleDateFormat("MMM d", Locale.getDefault()).format(Date()) }
    val storageFreeGb = (storageTotalGb - storageUsedGb).coerceAtLeast(0f)
    val storageFrac = (storageUsedGb / storageTotalGb.coerceAtLeast(1f)).coerceIn(0.05f, 1f)

    Row(
        modifier = modifier
            .then(
                if (isCustomizing) {
                    Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.2.dp, Color.White.copy(alpha = 0.48f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                } else {
                    Modifier
                }
            ),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Live Battery Ring
        ComplicationRing(
            progress = (batteryPercent / 100f).coerceIn(0.05f, 1f),
            ringColor = if (isCharging) Color(0xFF34D399) else Color.White,
            topIcon = if (isCharging) Icons.Rounded.BatteryChargingFull else null,
            label = "$batteryPercent%"
        )
        // 2. Day / Date Ring
        ComplicationRing(
            progress = 0.72f,
            ringColor = Color(0xFF38BDF8),
            topIcon = Icons.Rounded.CalendarToday,
            label = dateBadge
        )
        // 3. Device Free Storage Ring
        ComplicationRing(
            progress = storageFrac,
            ringColor = Color(0xFFFBBF24),
            topIcon = Icons.Rounded.Storage,
            label = "${storageFreeGb.toInt()}G"
        )
    }
}

@Composable
private fun ComplicationRing(
    progress: Float,
    ringColor: Color,
    topIcon: androidx.compose.ui.graphics.vector.ImageVector?,
    label: String
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.26f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
            drawArc(
                color = Color.White.copy(alpha = 0.22f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor.copy(alpha = 0.92f),
                startAngle = 135f,
                sweepAngle = 270f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (topIcon != null) {
                Icon(topIcon, null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (topIcon != null) 11.sp else 12.sp,
                    color = Color.White
                ),
                maxLines = 1
            )
        }
    }
}

/**
 * iOS 26 Liquid Glass Media Player card matching references #2 and #4.
 */
@Composable
fun LockScreenMediaPlayerCard(
    title: String,
    artist: String,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    albumArt: ImageBitmap?,
    sourceIcon: ImageBitmap?,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenSourceApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(0L)
    val safePos = if (safeDuration > 0L) positionMs.coerceIn(0L, safeDuration) else positionMs.coerceAtLeast(0L)
    val progress = if (safeDuration > 0L) (safePos.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) else if (isPlaying) 0.42f else 0.18f

    LiquidGlassSurface(
        shape = RoundedCornerShape(28.dp),
        glassIntensity = 0.72f,
        specularBorders = true,
        tintColor = Color(0xFF141820),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .testTag("lock_media_player_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSourceApp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF283548), Color(0xFF121722))
                            )
                        )
                        .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val cover = albumArt ?: sourceIcon
                    if (cover != null) {
                        Image(
                            bitmap = cover,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.ifBlank { "Now Playing" },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist.ifBlank { "Media Audio" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.74f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Audio waveform",
                    tint = Color.White.copy(alpha = if (isPlaying) 0.90f else 0.45f),
                    modifier = Modifier.size(20.dp)
                )
            }

            // Progress bar & elapsed / remaining time labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (safeDuration > 0L) {
                    Text(
                        text = formatMediaTime(safePos),
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f))
                    )
                }
                if (safeDuration > 0L) {
                    Text(
                        text = "-${formatMediaTime((safeDuration - safePos).coerceAtLeast(0L))}",
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    )
                }
            }

            // Playback controls row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastRewind,
                    contentDescription = "Previous track",
                    tint = Color.White,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPrevious)
                        .padding(9.dp)
                )
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPlayPause)
                        .padding(8.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = "Next track",
                    tint = Color.White,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNext)
                        .padding(9.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.SpeakerGroup,
                    contentDescription = "Audio output",
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSourceApp)
                        .padding(9.dp)
                )
            }
        }
    }
}

private fun formatMediaTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

/**
 * iOS-style Lock Screen Notification Stack supporting Stack, List, and Count presentation modes,
 * real notification tap-to-open, swipe-to-dismiss, Clear All, and Notification Access prompt.
 */
@Composable
fun LockScreenNotificationStack(
    notifications: List<LockScreenNotification>,
    hasNotificationAccess: Boolean,
    style: LockNotificationStyle,
    appIcons: Map<String, ImageBitmap>,
    isExpanded: Boolean,
    onToggleExpanded: (Boolean) -> Unit,
    onOpenNotification: (LockScreenNotification) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAll: () -> Unit,
    onEnableNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resolvedExternalIcons = remember { mutableStateMapOf<String, ImageBitmap>() }

    // Lazily decode icons for notification packages not already in the launcher's cached appIcons map
    val missingPkgs = remember(notifications, appIcons) {
        notifications.map { it.packageName }.distinct().filter {
            it !in appIcons && it !in resolvedExternalIcons
        }
    }
    LaunchedEffect(missingPkgs) {
        if (missingPkgs.isEmpty()) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            buildMap<String, ImageBitmap> {
                missingPkgs.forEach { pkg ->
                    runCatching {
                        val drawable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pm.getApplicationIcon(
                                pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getApplicationIcon(pkg)
                        }
                        put(pkg, drawable.toBitmap(96, 96).asImageBitmap())
                    }
                }
            }
        }
        resolvedExternalIcons.putAll(loaded)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .animateContentSize(spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!hasNotificationAccess) {
            LiquidGlassSurface(
                shape = CircleShape,
                glassIntensity = 0.68f,
                specularBorders = true,
                tintColor = Color(0xFF141824),
                modifier = Modifier
                    .clickable(onClick = onEnableNotificationAccess)
                    .testTag("lock_enable_notif_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Allow Notifications",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
            return@Column
        }

        if (notifications.isEmpty()) return@Column

        when {
            style == LockNotificationStyle.COUNT && !isExpanded -> {
                LiquidGlassSurface(
                    shape = CircleShape,
                    glassIntensity = 0.70f,
                    specularBorders = true,
                    tintColor = Color(0xFF141824),
                    modifier = Modifier
                        .clickable { onToggleExpanded(true) }
                        .testTag("lock_notification_count_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        val countLabel = if (notifications.size == 1) "1 Notification" else "${notifications.size} Notifications"
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }

            style == LockNotificationStyle.STACK && !isExpanded && notifications.size > 1 -> {
                val topNotif = notifications.first()
                val stackDepth = (notifications.size - 1).coerceAtMost(2)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = (stackDepth * 10).dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (stackDepth >= 2) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .height(64.dp)
                                .offset(y = 20.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                        )
                    }
                    if (stackDepth >= 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.94f)
                                .height(66.dp)
                                .offset(y = 10.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF181E2B).copy(alpha = 0.45f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                        )
                    }
                    LockNotificationCard(
                        item = topNotif,
                        iconBitmap = appIcons[topNotif.packageName] ?: resolvedExternalIcons[topNotif.packageName],
                        extraCountBadge = "+${notifications.size - 1}",
                        onClick = { onToggleExpanded(true) },
                        onDismiss = { onDismissNotification(topNotif.key) }
                    )
                }
            }

            else -> {
                // Expanded or LIST mode: Notification Center header + scrollable iOS cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Notification Center",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (style != LockNotificationStyle.LIST && (notifications.size > 1 || style == LockNotificationStyle.COUNT)) {
                            Surface(
                                onClick = { onToggleExpanded(false) },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text("Collapse", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                        if (notifications.any { it.isClearable }) {
                            Surface(
                                onClick = onClearAll,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.20f),
                                modifier = Modifier.testTag("lock_notifications_clear_all")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text("Clear", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 270.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = notifications,
                        key = { it.key }
                    ) { notif ->
                        LockNotificationCard(
                            item = notif,
                            iconBitmap = appIcons[notif.packageName] ?: resolvedExternalIcons[notif.packageName],
                            extraCountBadge = if (notif.groupCount > 1) "${notif.groupCount}" else null,
                            onClick = { onOpenNotification(notif) },
                            onDismiss = if (notif.isClearable) {
                                { onDismissNotification(notif.key) }
                            } else null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LockNotificationCard(
    item: LockScreenNotification,
    iconBitmap: ImageBitmap?,
    extraCountBadge: String?,
    onClick: () -> Unit,
    onDismiss: (() -> Unit)?
) {
    var swipeOffsetX by remember(item.key) { mutableFloatStateOf(0f) }
    val animatedX by animateFloatAsState(
        targetValue = swipeOffsetX,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
        label = "notifSwipe"
    )
    val relTime = remember(item.postTimeMs) { formatRelativeNotificationTime(item.postTimeMs) }

    LiquidGlassSurface(
        shape = RoundedCornerShape(24.dp),
        glassIntensity = 0.74f,
        specularBorders = true,
        tintColor = Color(0xFF141926),
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(animatedX.roundToInt(), 0) }
            .graphicsLayer {
                alpha = (1f - (abs(animatedX) / 360f)).coerceIn(0.35f, 1f)
            }
            .pointerInput(item.key, onDismiss) {
                if (onDismiss != null) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, dx ->
                            swipeOffsetX = (swipeOffsetX + dx).coerceIn(-340f, 340f)
                        },
                        onDragEnd = {
                            if (abs(swipeOffsetX) > 150f) {
                                onDismiss()
                            } else {
                                swipeOffsetX = 0f
                            }
                        },
                        onDragCancel = { swipeOffsetX = 0f }
                    )
                }
            }
            .clickable(onClick = onClick)
            .testTag("lock_notification_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = item.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = item.appName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!extraCountBadge.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = extraCountBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = relTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatRelativeNotificationTime(postTimeMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - postTimeMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86400L}d ago"
    }
}
