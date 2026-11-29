package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AestheticThemePack
import com.example.model.ClockStyle
import com.example.model.LauncherUiState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.resolveArtworkResId
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val OvalPortraitShape = GenericShape { size, _ ->
    addOval(Rect(0f, 0f, size.width, size.height))
}

@Composable
fun IosLockScreenOverlay(
    uiState: LauncherUiState,
    onUnlock: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(5000L)
        }
    }

    val timeFmt = remember(config.use24HourClock) {
        SimpleDateFormat(if (config.use24HourClock) "HH:mm" else "h:mm", Locale.getDefault())
    }
    val dateFmt = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()) }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
        label = "lockDrag"
    )

    val unlockProgress = (-animatedOffsetY / 360f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedOffsetY.roundToInt()) }
            .graphicsLayer { alpha = 1f - (unlockProgress * 0.45f) }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dy ->
                        val next = (dragOffsetY + dy).coerceAtMost(0f)
                        dragOffsetY = next
                    },
                    onDragEnd = {
                        if (dragOffsetY < -140f) {
                            onUnlock()
                        }
                        dragOffsetY = 0f
                    },
                    onDragCancel = { dragOffsetY = 0f }
                )
            }
            .testTag("ios_lock_screen")
    ) {
        WallpaperBackdrop(
            config = config,
            parallaxProgress = 0f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + 26.dp, bottom = navBottom + 22.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Date + Huge Lock Screen Clock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = dateFmt.format(now),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )

                val clockFont = when (config.clockStyle) {
                    ClockStyle.RENAISSANCE_ITALIC -> CormorantGaramondFamily
                    ClockStyle.EDITORIAL_SERIF -> PlayfairDisplayFamily
                    ClockStyle.MODERN_GEOMETRIC -> PlusJakartaSansFamily
                    ClockStyle.BOLD_EXPRESSIVE -> SpaceGroteskFamily
                }
                Text(
                    text = timeFmt.format(now),
                    style = TextStyle(
                        fontFamily = clockFont,
                        fontWeight = FontWeight.Bold,
                        fontStyle = if (config.clockStyle == ClockStyle.RENAISSANCE_ITALIC) FontStyle.Italic else FontStyle.Normal,
                        fontSize = 84.sp,
                        letterSpacing = (-2).sp,
                        color = if (config.activeThemePack == AestheticThemePack.CRIMSON_VELVET) {
                            Color(0xFFEADBC4)
                        } else {
                            Color.White
                        }
                    )
                )

                Text(
                    text = "${config.activeFocusMode.title} • ${uiState.telemetry.batteryPercent}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Centerpiece Framed Painting (Gilded Oval Frame or Fresco Showcase)
            val centerRes = when (config.activeThemePack) {
                AestheticThemePack.CRIMSON_VELVET -> R.drawable.img_art_crimson_swans
                AestheticThemePack.OCHRE_FRESCO -> R.drawable.img_art_baroque_angel
                else -> resolveArtworkResId(config.selectedArtwork)
            }
            Box(
                modifier = Modifier
                    .size(width = 216.dp, height = 274.dp)
                    .clip(OvalPortraitShape)
                    .background(Color(0xFF1E130B))
                    .border(
                        width = 6.dp,
                        brush = Brush.linearGradient(
                            listOf(AntiqueGoldLight, AntiqueGoldDark, AntiqueGoldLight, Color(0xFF593D16))
                        ),
                        shape = OvalPortraitShape
                    )
                    .padding(8.dp)
                    .border(1.5.dp, AntiqueGoldLight.copy(alpha = 0.8f), OvalPortraitShape)
            ) {
                Image(
                    painter = painterResource(id = centerRes),
                    contentDescription = "Lock screen framed artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(OvalPortraitShape)
                )
            }

            // Bottom Lock Screen Action Bar: Flashlight (Left) | Swipe Up Pill | Camera (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onToggleTorch,
                    shape = CircleShape,
                    color = if (uiState.telemetry.torchEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Black.copy(alpha = 0.42f)
                    },
                    modifier = Modifier.size(52.dp).testTag("lock_torch_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (uiState.telemetry.torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            contentDescription = "Flashlight",
                            tint = if (uiState.telemetry.torchEnabled) MaterialTheme.colorScheme.onPrimary else Color.White
                        )
                    }
                }

                LiquidGlassSurface(
                    shape = CircleShape,
                    glassIntensity = config.glassIntensity,
                    specularBorders = true,
                    blendPreset = config.blendPreset,
                    modifier = Modifier
                        .clickable { onUnlock() }
                        .testTag("lock_unlock_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowUp, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("Swipe up to unlock", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }

                Surface(
                    onClick = onOpenCamera,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.42f),
                    modifier = Modifier.size(52.dp).testTag("lock_camera_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Open Camera",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
