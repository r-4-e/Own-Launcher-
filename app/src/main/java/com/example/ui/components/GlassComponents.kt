package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppEntry
import com.example.model.CuratedArtwork
import com.example.model.GlassTintEffect
import com.example.model.HomeFolder
import com.example.model.IconShapeStyle
import com.example.model.IconVisualStyle
import com.example.model.LauncherConfig
import com.example.model.OsBlendPreset
import com.example.model.WallpaperPreset
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.AntiqueGoldLight
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalAetherVisualConfig = staticCompositionLocalOf { LauncherConfig() }

val ScallopedFlowerShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseR = minOf(cx, cy) * 0.89f
    val amp = minOf(cx, cy) * 0.105f
    val lobes = 8
    val steps = 120
    for (i in 0..steps) {
        val theta = (i.toFloat() / steps) * 2f * PI.toFloat()
        val r = baseR + amp * cos(lobes * theta)
        val x = cx + r * cos(theta)
        val y = cy + r * sin(theta)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun resolveIconShape(style: IconShapeStyle, customRadiusFraction: Float = 0.28f): Shape = when (style) {
    IconShapeStyle.SQUIRCLE -> RoundedCornerShape(percent = 28)
    IconShapeStyle.CIRCLE -> CircleShape
    IconShapeStyle.SCALLOPED -> ScallopedFlowerShape
    IconShapeStyle.PEBBLE -> RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 10.dp,
        bottomStart = 10.dp,
        bottomEnd = 24.dp
    )
    IconShapeStyle.ROUNDED_SQUARE -> RoundedCornerShape(14.dp)
    IconShapeStyle.CUSTOM -> RoundedCornerShape(percent = (customRadiusFraction.coerceIn(0.06f, 0.50f) * 100).toInt())
}

@DrawableRes
fun resolveArtworkResId(artwork: CuratedArtwork): Int = when (artwork) {
    CuratedArtwork.OPHELIA -> R.drawable.img_art_ophelia
    CuratedArtwork.CREATION_HANDS -> R.drawable.img_art_creation_hands
    CuratedArtwork.SUNBEAMS -> R.drawable.img_art_sunbeams
    CuratedArtwork.CRIMSON_SWANS -> R.drawable.img_art_crimson_swans
    CuratedArtwork.GILDED_ROSES -> R.drawable.img_art_gilded_roses
    CuratedArtwork.GILDED_LANDSCAPE -> R.drawable.img_art_gilded_landscape
    CuratedArtwork.FRESCO_CLOUDS -> R.drawable.img_art_fresco_clouds
    CuratedArtwork.BAROQUE_ANGEL -> R.drawable.img_art_baroque_angel
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    glassIntensity: Float = 0.65f,
    specularBorders: Boolean = true,
    blendPreset: OsBlendPreset = OsBlendPreset.HYBRID_FUSION,
    tintColor: Color = MaterialTheme.colorScheme.surface,
    accentGlow: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    val visualConfig = LocalAetherVisualConfig.current
    val useGlass = visualConfig.liquidGlassEnabled
    val effectiveGlow = if (visualConfig.blueGlassEffect) {
        when (visualConfig.glassTintEffect) {
            GlassTintEffect.ORION_BLUE -> Color(0xFF38BDF8)
            GlassTintEffect.SAPPHIRE -> Color(0xFF3B82F6)
            GlassTintEffect.AMBER_GOLD -> Color(0xFFF59E0B)
            GlassTintEffect.ROSE_QUARTZ -> Color(0xFFF472B6)
            GlassTintEffect.WALLPAPER_MATCH -> visualConfig.extractedPrimaryColor?.let { Color(it) } ?: accentGlow
            GlassTintEffect.NEUTRAL_FROST -> accentGlow
        }
    } else {
        accentGlow
    }
    val tintedSurface = if (visualConfig.blueGlassEffect) {
        lerp(tintColor, effectiveGlow, 0.16f)
    } else {
        tintColor
    }

    if (!useGlass) {
        val solidBg = tintedSurface.copy(alpha = 0.88f)
        val flatBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)
        Box(
            modifier = modifier
                .clip(shape)
                .background(color = solidBg, shape = shape)
                .border(width = 0.9.dp, color = flatBorder, shape = shape)
        ) {
            content()
        }
        return
    }

    val bgAlpha = when (blendPreset) {
        OsBlendPreset.LIQUID_GLASS -> (0.14f + glassIntensity * 0.18f).coerceIn(0.12f, 0.36f)
        OsBlendPreset.MATERIAL_EXPRESSIVE -> (0.40f + glassIntensity * 0.24f).coerceIn(0.34f, 0.68f)
        OsBlendPreset.HYBRID_FUSION -> (0.18f + glassIntensity * 0.22f).coerceIn(0.16f, 0.44f)
    }

    val containerBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (blendPreset == OsBlendPreset.MATERIAL_EXPRESSIVE) 0.14f else 0.28f * glassIntensity),
            tintedSurface.copy(alpha = bgAlpha),
            effectiveGlow.copy(alpha = (if (visualConfig.blueGlassEffect) 0.22f else 0.14f) * glassIntensity)
        ),
        start = Offset.Zero,
        end = Offset(900f, 900f)
    )

    val borderBrush = if (specularBorders) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.68f),
                effectiveGlow.copy(alpha = if (visualConfig.blueGlassEffect) 0.55f else 0.38f),
                Color.White.copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.outline.copy(alpha = 0.40f),
                MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush = containerBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
    ) {
        content()
    }
}

@Composable
fun WallpaperBackdrop(
    config: LauncherConfig,
    parallaxProgress: Float,
    extraBlurDp: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val totalBlur = if (config.blurEnabled) {
        (config.wallpaperBlurDp.dp + extraBlurDp).coerceAtLeast(0.dp)
    } else {
        0.dp
    }
    val parallaxShiftX = if (config.wallpaperParallax) -parallaxProgress * 36f else 0f

    val blurModifier = if (totalBlur > 0.5.dp) Modifier.blur(totalBlur) else Modifier
    val transformModifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
            scaleX = if (config.wallpaperParallax) 1.12f else 1.02f
            scaleY = if (config.wallpaperParallax) 1.12f else 1.02f
            translationX = parallaxShiftX
        }
        .then(blurModifier)

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF0A0806))) {
        val customFile = config.customWallpaperPath?.let { File(it) }?.takeIf { it.exists() }
        Crossfade(
            targetState = Triple(config.wallpaperPreset, config.customWallpaperPath, customFile != null),
            animationSpec = tween(durationMillis = if (config.animationsEnabled) 480 else 0),
            label = "wallpaper_crossfade"
        ) { (preset, customPath, hasCustom) ->
            val targetFile = if (preset == WallpaperPreset.CUSTOM_PHOTO && hasCustom && customPath != null) {
                File(customPath)
            } else null

            if (targetFile != null && targetFile.exists()) {
                AsyncImage(
                    model = targetFile,
                    contentDescription = "Custom launcher wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = transformModifier
                )
            } else {
                val resId = when (preset) {
                    WallpaperPreset.SEPIA_RENAISSANCE -> R.drawable.img_wallpaper_sepia_renaissance
                    WallpaperPreset.CRIMSON_VELVET -> R.drawable.img_wallpaper_crimson_velvet
                    WallpaperPreset.OCHRE_FRESCO -> R.drawable.img_wallpaper_ochre_fresco
                    WallpaperPreset.AURORA_GLASS -> R.drawable.img_wallpaper_aurora_glass
                    WallpaperPreset.OBSIDIAN_PRISM -> R.drawable.img_wallpaper_obsidian_prism
                    WallpaperPreset.SOLAR_SILK -> R.drawable.img_wallpaper_solar_silk
                    WallpaperPreset.CUSTOM_PHOTO -> R.drawable.img_wallpaper_sepia_renaissance
                }
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = "Launcher wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = transformModifier
                )
            }
        }

        val focusExtraDim = when (config.activeFocusMode) {
            com.example.model.FocusMode.SLEEP -> 0.20f
            com.example.model.FocusMode.DEEP_FOCUS -> 0.10f
            else -> 0f
        }
        val finalDim = (config.wallpaperDimAlpha + focusExtraDim).coerceIn(0f, 0.65f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = finalDim * 0.45f),
                            Color.Black.copy(alpha = finalDim * 0.15f),
                            Color.Black.copy(alpha = (finalDim * 0.85f).coerceAtMost(0.55f))
                        )
                    )
                )
        )
    }
}

@Composable
fun NotificationBadgeBubble(
    count: Int,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val text = if (count > 999) "999+" else count.toString()
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
            .clip(CircleShape)
            .background(Color(0xFFFF3B30), CircleShape)
            .border(1.dp, Color(0x44000000), CircleShape)
            .padding(horizontal = if (text.length > 1) 5.dp else 0.dp)
            .testTag("notification_badge_bubble"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: AppEntry,
    iconBitmap: ImageBitmap?,
    config: LauncherConfig,
    showLabel: Boolean = config.showAppLabels,
    isEditMode: Boolean = false,
    notificationCount: Int = 0,
    onRemoveFromHome: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val shape = resolveIconShape(config.iconShape, config.iconCornerRadiusFraction)
    val iconSize = config.iconCustomSizeDp.coerceIn(44f, 72f).dp
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && config.animationsEnabled) 0.89f else 1f,
        animationSpec = if (config.animationsEnabled) {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        } else {
            tween(0)
        },
        label = "icon_press_scale"
    )

    val jiggleAngle = if (isEditMode && config.animationsEnabled && config.jiggleOnEdit) {
        val transition = rememberInfiniteTransition(label = "jiggle")
        val angle by transition.animateFloat(
            initialValue = -1.8f,
            targetValue = 1.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(140),
                repeatMode = RepeatMode.Reverse
            ),
            label = "jiggleAngle"
        )
        angle
    } else 0f

    val iconFilter = when (config.iconVisualStyle) {
        IconVisualStyle.RADIANT_GLASS -> null
        IconVisualStyle.CLEAR_GLASS -> {
            val matrix = ColorMatrix().apply { setToSaturation(0.18f) }
            ColorFilter.colorMatrix(matrix)
        }
        IconVisualStyle.DARK_ICONS -> {
            val matrix = ColorMatrix().apply { setToSaturation(0.72f) }
            ColorFilter.colorMatrix(matrix)
        }
        IconVisualStyle.TINTED_MONOCHROME -> {
            val matrix = ColorMatrix().apply { setToSaturation(0.08f) }
            ColorFilter.colorMatrix(matrix)
        }
        IconVisualStyle.VINTAGE_GOLD -> {
            val matrix = ColorMatrix().apply { setToSaturation(0.55f) }
            ColorFilter.colorMatrix(matrix)
        }
        IconVisualStyle.ORIGINAL -> null
    }

    Column(
        modifier = modifier
            .testTag("app_tile_${app.packageName}")
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .rotate(jiggleAngle)
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (config.hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                },
                onLongClick = {
                    if (config.hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onLongClick()
                }
            )
            .padding(vertical = 5.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(shape)
                    .then(
                        when (config.iconVisualStyle) {
                            IconVisualStyle.RADIANT_GLASS -> Modifier
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(
                                    1.2.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.62f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                            Color.White.copy(alpha = 0.16f)
                                        )
                                    ),
                                    shape
                                )
                            IconVisualStyle.CLEAR_GLASS -> Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.28f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.44f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                        )
                                    )
                                )
                                .border(
                                    1.1.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.60f),
                                            Color.White.copy(alpha = 0.16f)
                                        )
                                    ),
                                    shape
                                )
                            IconVisualStyle.DARK_ICONS -> Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF1E222E),
                                            Color(0xFF0E1118)
                                        )
                                    )
                                )
                                .border(
                                    1.1.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.26f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                            Color.Black.copy(alpha = 0.4f)
                                        )
                                    ),
                                    shape
                                )
                            IconVisualStyle.TINTED_MONOCHROME -> Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = (0.45f + config.iconTintStrength * 0.48f).coerceAtMost(0.95f)),
                                            MaterialTheme.colorScheme.primary.copy(alpha = (0.28f + config.iconTintStrength * 0.42f).coerceAtMost(0.85f))
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.34f), shape)
                            IconVisualStyle.VINTAGE_GOLD -> Modifier
                                .background(Color(0xFF231312))
                                .border(
                                    2.2.dp,
                                    Brush.linearGradient(
                                        listOf(AntiqueGoldLight, AntiqueGoldDark, AntiqueGoldLight)
                                    ),
                                    shape
                                )
                            IconVisualStyle.ORIGINAL -> Modifier
                                .border(0.6.dp, Color.White.copy(alpha = 0.22f), shape)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    val innerPadding = when (config.iconVisualStyle) {
                        IconVisualStyle.RADIANT_GLASS -> 0.dp
                        IconVisualStyle.ORIGINAL -> 0.dp
                        IconVisualStyle.DARK_ICONS -> 5.dp
                        IconVisualStyle.VINTAGE_GOLD -> 4.dp
                        IconVisualStyle.CLEAR_GLASS -> 6.dp
                        IconVisualStyle.TINTED_MONOCHROME -> 6.dp
                    }
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app.displayName,
                        contentScale = ContentScale.Crop,
                        colorFilter = iconFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .clip(shape)
                            .graphicsLayer {
                                alpha = when (config.iconVisualStyle) {
                                    IconVisualStyle.CLEAR_GLASS -> 0.86f
                                    IconVisualStyle.DARK_ICONS -> 0.92f
                                    IconVisualStyle.TINTED_MONOCHROME -> 0.90f
                                    else -> 1f
                                }
                            }
                    )
                    when (config.iconVisualStyle) {
                        IconVisualStyle.RADIANT_GLASS -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.20f),
                                                Color.Transparent,
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }
                        IconVisualStyle.CLEAR_GLASS -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.22f),
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.14f)
                                            )
                                        )
                                    )
                            )
                        }
                        IconVisualStyle.DARK_ICONS -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.14f),
                                                Color.Black.copy(alpha = 0.28f)
                                            )
                                        )
                                    )
                            )
                        }
                        IconVisualStyle.TINTED_MONOCHROME -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = (0.12f + config.iconTintStrength * 0.28f).coerceAtMost(0.45f)),
                                        shape = shape
                                    )
                            )
                        }
                        IconVisualStyle.VINTAGE_GOLD -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x284B2A14))
                            )
                        }
                        IconVisualStyle.ORIGINAL -> Unit
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = app.displayName,
                        tint = Color.White,
                        modifier = Modifier.size(iconSize * 0.55f)
                    )
                }
            }

            if (isEditMode && onRemoveFromHome != null) {
                Surface(
                    onClick = onRemoveFromHome,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Remove ${app.displayName}",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else if (config.showNotificationBadges && notificationCount > 0) {
                NotificationBadgeBubble(
                    count = notificationCount,
                    modifier = Modifier.offset(x = 5.dp, y = (-5).dp)
                )
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.displayName,
                style = MaterialTheme.typography.labelMedium.merge(
                    TextStyle(
                        color = Color.White,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.78f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(iconSize + 14.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeFolderTile(
    folder: HomeFolder,
    folderApps: List<AppEntry>,
    appIcons: Map<String, ImageBitmap>,
    config: LauncherConfig,
    isEditMode: Boolean = false,
    notificationCount: Int = 0,
    onRemove: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit = onClick,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val shape = resolveIconShape(config.iconShape, config.iconCornerRadiusFraction)
    val iconSize = config.iconCustomSizeDp.coerceIn(44f, 72f).dp
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && config.animationsEnabled) 0.91f else 1f,
        animationSpec = if (config.animationsEnabled) {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        } else {
            tween(0)
        },
        label = "folder_press_scale"
    )

    Column(
        modifier = modifier
            .testTag("home_folder_tile_${folder.id}")
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (config.hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                },
                onLongClick = {
                    if (config.hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onLongClick()
                }
            )
            .padding(vertical = 5.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            LiquidGlassSurface(
                shape = shape,
                glassIntensity = config.glassIntensity.coerceAtLeast(0.72f),
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier.size(iconSize)
            ) {
                val previewApps = folderApps.take(4)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (rowIdx in 0 until 2) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (colIdx in 0 until 2) {
                                val app = previewApps.getOrNull(rowIdx * 2 + colIdx)
                                val miniShape = RoundedCornerShape(5.dp)
                                val bmp = app?.let { appIcons[it.packageName] }
                                Box(
                                    modifier = Modifier
                                        .size((iconSize - 18.dp) / 2f)
                                        .clip(miniShape)
                                        .background(
                                            if (app != null) Color.White.copy(alpha = 0.14f)
                                            else Color.Transparent
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = app.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(miniShape)
                                        )
                                    } else if (app != null) {
                                        Icon(
                                            imageVector = Icons.Rounded.Apps,
                                            contentDescription = app.displayName,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isEditMode && onRemove != null) {
                Surface(
                    onClick = onRemove,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Ungroup ${folder.name}",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else if (config.showNotificationBadges && notificationCount > 0) {
                NotificationBadgeBubble(
                    count = notificationCount,
                    modifier = Modifier.offset(x = 5.dp, y = (-5).dp)
                )
            }
        }

        if (config.showAppLabels) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelMedium.merge(
                    TextStyle(
                        color = Color.White,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.78f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(iconSize + 14.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LargeHomeFolderTile(
    folder: HomeFolder,
    folderApps: List<AppEntry>,
    appIcons: Map<String, ImageBitmap>,
    config: LauncherConfig,
    isEditMode: Boolean = false,
    notificationCount: Int = 0,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenFolder: () -> Unit,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(config.glassCornerRadiusDp.coerceIn(20f, 32f).dp)
    val iconShape = resolveIconShape(config.iconShape, config.iconCornerRadiusFraction)

    Column(
        modifier = modifier
            .testTag("large_home_folder_tile_${folder.id}")
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopEnd
        ) {
            LiquidGlassSurface(
                shape = shape,
                glassIntensity = config.glassIntensity.coerceAtLeast(0.75f),
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier
                    .fillMaxSize()
                    .combinedClickable(
                        onClick = { onOpenFolder() },
                        onLongClick = {
                            if (config.hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onOpenFolder()
                        }
                    )
            ) {
                val directApps = folderApps.take(8)
                val hasOverflow = folderApps.size > 8
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (r in 0 until 3) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (c in 0 until 3) {
                                val slotIdx = r * 3 + c
                                if (slotIdx == 8 && (hasOverflow || folderApps.size < 9)) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(iconShape)
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .combinedClickable(onClick = onOpenFolder),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreHoriz,
                                            contentDescription = "Open ${folder.name}",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    val app = directApps.getOrNull(slotIdx)
                                    val bmp = app?.let { appIcons[it.packageName] }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(iconShape)
                                            .background(if (app != null) Color.White.copy(alpha = 0.10f) else Color.Transparent)
                                            .then(
                                                if (app != null) {
                                                    Modifier.combinedClickable(
                                                        onClick = {
                                                            if (config.hapticsEnabled) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            }
                                                            onLaunchApp(app)
                                                        },
                                                        onLongClick = onOpenFolder
                                                    )
                                                } else Modifier
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = app.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(iconShape)
                                            )
                                        } else if (app != null) {
                                            Icon(
                                                imageVector = Icons.Rounded.Apps,
                                                contentDescription = app.displayName,
                                                tint = Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isEditMode && onRemove != null) {
                Surface(
                    onClick = onRemove,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Ungroup ${folder.name}",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else if (config.showNotificationBadges && notificationCount > 0) {
                NotificationBadgeBubble(
                    count = notificationCount,
                    modifier = Modifier.offset(x = 5.dp, y = (-5).dp)
                )
            }
        }

        if (config.showAppLabels) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelMedium.merge(
                    TextStyle(
                        color = Color.White,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.78f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AetherHubTile(
    config: LauncherConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val shape = resolveIconShape(config.iconShape, config.iconCornerRadiusFraction)
    val iconSize = config.iconCustomSizeDp.coerceIn(44f, 72f).dp
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && config.animationsEnabled) 0.89f else 1f,
        animationSpec = if (config.animationsEnabled) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        } else tween(0),
        label = "aether_hub_scale"
    )

    Column(
        modifier = modifier
            .testTag("home_aether_hub_tile")
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (config.hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                }
            )
            .padding(vertical = 5.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(shape)
                .border(
                    1.4.dp,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.24f)
                        )
                    ),
                    shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_aether_fg),
                contentDescription = "Aether Settings Hub",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(shape)
            )
        }
        if (config.showAppLabels) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "Aether",
                style = MaterialTheme.typography.labelMedium.merge(
                    TextStyle(
                        color = Color.White,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.78f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(iconSize + 14.dp)
            )
        }
    }
}
