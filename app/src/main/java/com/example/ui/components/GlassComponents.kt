package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppEntry
import com.example.model.IconShapeStyle
import com.example.model.IconVisualStyle
import com.example.model.LauncherConfig
import com.example.model.OsBlendPreset
import com.example.model.WallpaperPreset
import java.io.File

fun resolveIconShape(style: IconShapeStyle): Shape = when (style) {
    IconShapeStyle.SQUIRCLE -> RoundedCornerShape(percent = 28)
    IconShapeStyle.CIRCLE -> CircleShape
    IconShapeStyle.PEBBLE -> RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 10.dp,
        bottomStart = 10.dp,
        bottomEnd = 24.dp
    )
    IconShapeStyle.ROUNDED_SQUARE -> RoundedCornerShape(14.dp)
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
    val bgAlpha = when (blendPreset) {
        OsBlendPreset.LIQUID_GLASS -> (0.14f + glassIntensity * 0.24f).coerceIn(0.12f, 0.45f)
        OsBlendPreset.MATERIAL_EXPRESSIVE -> (0.55f + glassIntensity * 0.30f).coerceIn(0.45f, 0.88f)
        OsBlendPreset.HYBRID_FUSION -> (0.24f + glassIntensity * 0.30f).coerceIn(0.20f, 0.62f)
    }

    val containerBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (blendPreset == OsBlendPreset.MATERIAL_EXPRESSIVE) 0.08f else 0.20f * glassIntensity),
            tintColor.copy(alpha = bgAlpha),
            accentGlow.copy(alpha = 0.08f * glassIntensity)
        ),
        start = Offset.Zero,
        end = Offset(900f, 900f)
    )

    val borderBrush = if (specularBorders) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.48f),
                accentGlow.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.16f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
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
    val totalBlur = (config.wallpaperBlurDp.dp + extraBlurDp).coerceAtLeast(0.dp)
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

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF060912))) {
        val customFile = config.customWallpaperPath?.let { File(it) }?.takeIf { it.exists() }
        if (config.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO && customFile != null) {
            AsyncImage(
                model = customFile,
                contentDescription = "Custom launcher wallpaper",
                contentScale = ContentScale.Crop,
                modifier = transformModifier
            )
        } else {
            val resId = when (config.wallpaperPreset) {
                WallpaperPreset.AURORA_GLASS -> R.drawable.img_wallpaper_aurora_glass
                WallpaperPreset.OBSIDIAN_PRISM -> R.drawable.img_wallpaper_obsidian_prism
                WallpaperPreset.SOLAR_SILK -> R.drawable.img_wallpaper_solar_silk
                WallpaperPreset.CUSTOM_PHOTO -> R.drawable.img_wallpaper_aurora_glass
            }
            Image(
                painter = painterResource(id = resId),
                contentDescription = "Launcher wallpaper",
                contentScale = ContentScale.Crop,
                modifier = transformModifier
            )
        }

        // Dynamic scrim for Focus Mode & readability
        val focusExtraDim = when (config.activeFocusMode) {
            com.example.model.FocusMode.SLEEP -> 0.24f
            com.example.model.FocusMode.DEEP_FOCUS -> 0.14f
            else -> 0f
        }
        val finalDim = (config.wallpaperDimAlpha + focusExtraDim).coerceIn(0f, 0.72f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = finalDim * 0.85f),
                            Color.Black.copy(alpha = finalDim * 0.55f),
                            Color.Black.copy(alpha = (finalDim + 0.14f).coerceAtMost(0.78f))
                        )
                    )
                )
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
    onRemoveFromHome: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val shape = resolveIconShape(config.iconShape)
    val iconSize = config.iconSize.sizeDp.dp

    val jiggleAngle = if (isEditMode) {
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

    val monochromeFilter = if (config.iconVisualStyle == IconVisualStyle.MONOCHROME_TONAL) {
        val matrix = ColorMatrix().apply { setToSaturation(0.1f) }
        ColorFilter.colorMatrix(matrix)
    } else null

    Column(
        modifier = modifier
            .testTag("app_tile_${app.packageName}")
            .rotate(jiggleAngle)
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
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
            .padding(vertical = 6.dp, horizontal = 4.dp),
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
                            IconVisualStyle.LIQUID_GLASS -> Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.28f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.48f), shape)
                            IconVisualStyle.MONOCHROME_TONAL -> Modifier
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), shape)
                            IconVisualStyle.ORIGINAL -> Modifier
                                .border(0.6.dp, Color.White.copy(alpha = 0.22f), shape)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    val innerPadding = if (config.iconVisualStyle == IconVisualStyle.ORIGINAL) 0.dp else 6.dp
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app.displayName,
                        contentScale = ContentScale.Crop,
                        colorFilter = monochromeFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .clip(shape)
                    )
                    if (config.iconVisualStyle == IconVisualStyle.LIQUID_GLASS) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.20f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.10f)
                                        )
                                    )
                                )
                        )
                    } else if (config.iconVisualStyle == IconVisualStyle.MONOCHROME_TONAL) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                    shape = shape
                                )
                        )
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
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.displayName,
                style = MaterialTheme.typography.labelMedium.merge(
                    TextStyle(
                        color = Color.White,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.72f),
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
