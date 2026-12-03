package com.example.ui.screens

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FocusMode
import com.example.model.LauncherUiState
import com.example.model.StudioTab
import com.example.ui.components.LiquidGlassSurface

@Composable
fun ControlCenterOverlay(
    uiState: LauncherUiState,
    onToggleTorch: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onResetBrightness: () -> Unit,
    onSelectFocusMode: (FocusMode) -> Unit,
    onCycleFocusMode: () -> Unit,
    onToggleMediaPlay: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onGlassIntensityChange: (Float) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onOpenStudio: (StudioTab) -> Unit,
    onOpenLockScreen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val telemetry = uiState.telemetry
    val live = uiState.liveActivity
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val hasRealMedia = live.hasActiveMediaSession && (live.isMusicPlaying || live.musicTitle.isNotBlank())
    val hasMedia = hasRealMedia || uiState.timerState.mediaPlaying
    val isMediaPlaying = live.isMusicPlaying || uiState.timerState.mediaPlaying
    val trackTitle = when {
        !hasMedia -> "Not Playing"
        live.musicTitle.isNotBlank() -> live.musicTitle
        live.isMusicPlaying -> "Music Playing"
        else -> uiState.timerState.trackTitle
    }
    val trackArtist = when {
        !hasMedia -> "Tap play to start"
        live.musicArtist.isNotBlank() -> live.musicArtist
        live.isMusicPlaying -> "Active Audio"
        else -> uiState.timerState.trackArtist
    }

    val brightnessFraction = if (config.screenBrightness < 0f) 0.72f else config.screenBrightness.coerceIn(0.08f, 1f)
    val volumeFraction = (telemetry.mediaVolume.toFloat() / telemetry.mediaMaxVolume.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xC2050811))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .padding(top = statusTop + 12.dp, bottom = navBottom + 18.dp, start = 18.dp, end = 18.dp)
            .testTag("control_center_overlay"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { },
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar: Studio quick button + status summary + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { onOpenStudio(StudioTab.PRESETS) },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.testTag("cc_open_studio")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.DashboardCustomize, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text("Aether Hub", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }

                Text(
                    text = "${telemetry.networkLabel} • ${telemetry.batteryPercent}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .testTag("control_center_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Control Center", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            // ROW 1 (Classic iOS Top Modules): 2x2 Connectivity Squircle + 2x2 Media Now Playing Card
            Row(
                modifier = Modifier.fillMaxWidth().height(166.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left: 2x2 Connectivity Glass Squircle
                LiquidGlassSurface(
                    shape = RoundedCornerShape(30.dp),
                    glassIntensity = config.glassIntensity,
                    specularBorders = config.specularBorders,
                    blendPreset = config.blendPreset,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IosControlCircle(
                                icon = Icons.Rounded.AirplanemodeActive,
                                contentDescription = "Airplane Mode",
                                active = !telemetry.isNetworkOnline,
                                activeColor = Color(0xFFF59E0B),
                                onClick = { onOpenSystemSettings(Settings.ACTION_AIRPLANE_MODE_SETTINGS) }
                            )
                            IosControlCircle(
                                icon = Icons.Rounded.CellTower,
                                contentDescription = "Mobile Data",
                                active = telemetry.isNetworkOnline,
                                activeColor = Color(0xFF22C55E),
                                onClick = {
                                    val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                                    } else Settings.ACTION_WIRELESS_SETTINGS
                                    onOpenSystemSettings(action)
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IosControlCircle(
                                icon = Icons.Rounded.Wifi,
                                contentDescription = "Wi-Fi",
                                active = telemetry.networkLabel == "Wi-Fi",
                                activeColor = Color(0xFF0A84FF),
                                onClick = {
                                    val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                                    } else Settings.ACTION_WIFI_SETTINGS
                                    onOpenSystemSettings(action)
                                }
                            )
                            IosControlCircle(
                                icon = Icons.Rounded.Bluetooth,
                                contentDescription = "Bluetooth",
                                active = true,
                                activeColor = Color(0xFF0A84FF),
                                onClick = { onOpenSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS) }
                            )
                        }
                    }
                }

                // Right: 2x2 iOS Media Now Playing Card
                LiquidGlassSurface(
                    shape = RoundedCornerShape(30.dp),
                    glassIntensity = config.glassIntensity,
                    specularBorders = config.specularBorders,
                    blendPreset = config.blendPreset,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = "Now Playing",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = when {
                                    isMediaPlaying -> "LIVE"
                                    hasMedia -> "PAUSED"
                                    else -> "IDLE"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isMediaPlaying) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.55f)
                            )
                        }

                        Column {
                            Text(
                                text = trackTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = trackArtist,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onSkipPrevious, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                            }
                            IconButton(
                                onClick = onToggleMediaPlay,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                            ) {
                                Icon(
                                    imageVector = if (isMediaPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play Pause",
                                    tint = Color.White
                                )
                            }
                            IconButton(onClick = onSkipNext, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White)
                            }
                        }
                    }
                }
            }

            // ROW 2: Left Tools + Focus Pill | Right Dual Vertical Pill Sliders (Brightness & Volume)
            Row(
                modifier = Modifier.fillMaxWidth().height(178.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left Half: 2x2 quick actions (Torch, Camera, Lock, Settings) + Focus Pill
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            glassIntensity = if (telemetry.torchEnabled) 0.92f else config.glassIntensity,
                            specularBorders = config.specularBorders,
                            blendPreset = config.blendPreset,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onToggleTorch() }
                                .testTag("cc_torch_toggle")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(if (telemetry.torchEnabled) Color.White.copy(alpha = 0.85f) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (telemetry.torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                    contentDescription = "Flashlight",
                                    tint = if (telemetry.torchEnabled) Color(0xFF0F172A) else Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            glassIntensity = config.glassIntensity,
                            specularBorders = config.specularBorders,
                            blendPreset = config.blendPreset,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onOpenCamera() }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = "Camera", tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                        }
                    }

                    // Wide iOS Focus Capsule
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(26.dp),
                        glassIntensity = config.glassIntensity,
                        specularBorders = config.specularBorders,
                        blendPreset = config.blendPreset,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clickable { onCycleFocusMode() }
                            .testTag("cc_focus_${config.activeFocusMode.name}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.DoNotDisturbOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Focus", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                                Text(config.activeFocusMode.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
                            }
                        }
                    }
                }

                // Right Half: Iconic iOS Vertical Pill Brightness & Volume Sliders
                Row(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IosVerticalPillSlider(
                        fraction = brightnessFraction,
                        icon = Icons.Rounded.Brightness6,
                        label = if (config.screenBrightness < 0f) "Auto" else "${(brightnessFraction * 100).toInt()}%",
                        onFractionChange = { f -> onBrightnessChange(f.coerceIn(0.08f, 1f)) },
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("cc_brightness_slider")
                    )
                    IosVerticalPillSlider(
                        fraction = volumeFraction,
                        icon = Icons.Rounded.VolumeUp,
                        label = "${(volumeFraction * 100).toInt()}%",
                        onFractionChange = { f ->
                            val targetVol = (f * telemetry.mediaMaxVolume).toInt().coerceIn(0, telemetry.mediaMaxVolume)
                            onVolumeChange(targetVol)
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("cc_volume_slider")
                    )
                }
            }

            // ROW 3: Quick iOS Circular Utility Buttons (Lock, Auto-Brightness Reset, System Settings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ControlCenterPillButton(
                    icon = Icons.Rounded.Lock,
                    label = "Lock",
                    onClick = onOpenLockScreen,
                    modifier = Modifier.weight(1f).testTag("cc_lock_screen")
                )
                ControlCenterPillButton(
                    icon = Icons.Rounded.Brightness6,
                    label = if (config.screenBrightness < 0f) "Auto Lux" else "Reset Lux",
                    onClick = onResetBrightness,
                    modifier = Modifier.weight(1f)
                )
                ControlCenterPillButton(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    onClick = { onOpenSystemSettings(Settings.ACTION_SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Liquid Glass Frost + Default Home footer
            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Liquid Glass Frost", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        Text("${(config.glassIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = config.glassIntensity,
                        onValueChange = onGlassIntensityChange,
                        valueRange = 0.15f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                        )
                    )
                    FilledTonalButton(
                        onClick = onOpenDefaultLauncher,
                        modifier = Modifier.fillMaxWidth().testTag("cc_default_launcher_button")
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            if (uiState.isDefaultLauncher) "Default Phone Launcher Active"
                            else "Set Aether as Default Phone Launcher"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IosControlCircle(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = CircleShape,
        color = if (active) activeColor else Color.White.copy(alpha = 0.14f),
        modifier = Modifier.size(56.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun IosVerticalPillSlider(
    fraction: Float,
    icon: ImageVector,
    label: String,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var liveFraction by remember(fraction) { mutableFloatStateOf(fraction) }
    val animatedFill by animateFloatAsState(
        targetValue = liveFraction.coerceIn(0.05f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "pill_slider_fill"
    )

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(28.dp))
    ) {
        val trackHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(trackHeightPx) {
                    detectVerticalDragGestures { _, dragAmount ->
                        val delta = -dragAmount / trackHeightPx
                        val next = (liveFraction + delta).coerceIn(0.05f, 1f)
                        liveFraction = next
                        onFractionChange(next)
                    }
                }
        ) {
            // Filled white glass track rising from the bottom
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(animatedFill)
                    .background(Color.White.copy(alpha = 0.88f))
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (animatedFill > 0.25f) Color(0xFF0F172A) else Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (animatedFill > 0.25f) Color(0xFF0F172A) else Color.White
                )
            }
        }
    }
}

@Composable
private fun ControlCenterPillButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
        }
    }
}
