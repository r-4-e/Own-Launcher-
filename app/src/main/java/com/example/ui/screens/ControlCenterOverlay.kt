package com.example.ui.screens

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.FocusMode
import com.example.model.LauncherConfig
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
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xB8050811))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .padding(top = statusTop + 10.dp, bottom = navBottom + 16.dp, start = 16.dp, end = 16.dp)
            .testTag("control_center_overlay"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* consume clicks inside panel */ },
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Control Center",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${telemetry.networkLabel} • Battery ${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("control_center_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Control Center", tint = Color.White)
                }
            }

            // Row 1: Connectivity + Hardware Quick Tiles (iOS 26 Glass + Android 16 Pill Tiles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Connectivity Quad Capsule
                LiquidGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    glassIntensity = config.glassIntensity,
                    specularBorders = config.specularBorders,
                    blendPreset = config.blendPreset,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickPillTile(
                                icon = Icons.Rounded.Wifi,
                                label = telemetry.networkLabel,
                                active = telemetry.isNetworkOnline,
                                onClick = {
                                    val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                                    } else {
                                        Settings.ACTION_WIFI_SETTINGS
                                    }
                                    onOpenSystemSettings(action)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            QuickPillTile(
                                icon = Icons.Rounded.Bluetooth,
                                label = "Bluetooth",
                                active = true,
                                onClick = { onOpenSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickPillTile(
                                icon = if (telemetry.torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                label = if (telemetry.torchEnabled) "Torch On" else "Torch",
                                active = telemetry.torchEnabled,
                                onClick = onToggleTorch,
                                modifier = Modifier.weight(1f).testTag("cc_torch_toggle")
                            )
                            QuickPillTile(
                                icon = Icons.Rounded.CameraAlt,
                                label = "Camera",
                                active = false,
                                onClick = onOpenCamera,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // System & Launcher Shortcuts Capsule
                LiquidGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    glassIntensity = config.glassIntensity,
                    specularBorders = config.specularBorders,
                    blendPreset = config.blendPreset,
                    modifier = Modifier.weight(0.85f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { onOpenStudio(StudioTab.PRESETS) },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth().testTag("cc_open_studio")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.DashboardCustomize, null, tint = MaterialTheme.colorScheme.primary)
                                Text("System Studio", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }

                        Surface(
                            onClick = onOpenLockScreen,
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth().testTag("cc_lock_screen")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, null, tint = Color.White)
                                Text("Lock Screen", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }

                        Surface(
                            onClick = { onOpenSystemSettings(Settings.ACTION_SETTINGS) },
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Settings, null, tint = Color.White)
                                Text("Settings", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Brightness & Media Volume Expressive Sliders
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Brightness
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Brightness6, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Display Brightness", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                        if (config.screenBrightness > 0f) {
                            Text(
                                text = "Reset Auto",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onResetBrightness() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Slider(
                        value = if (config.screenBrightness < 0f) 0.7f else config.screenBrightness,
                        onValueChange = onBrightnessChange,
                        valueRange = 0.08f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier.testTag("cc_brightness_slider")
                    )

                    // Media Volume
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.VolumeUp, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Media Volume", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                        Text(
                            text = "${telemetry.mediaVolume}/${telemetry.mediaMaxVolume}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                    Slider(
                        value = telemetry.mediaVolume.toFloat(),
                        onValueChange = { onVolumeChange(it.toInt()) },
                        valueRange = 0f..telemetry.mediaMaxVolume.coerceAtLeast(1).toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier.testTag("cc_volume_slider")
                    )
                }
            }

            // Focus Mode Switcher
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Focus Environment", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FocusMode.entries.forEach { mode ->
                            val selected = config.activeFocusMode == mode
                            Surface(
                                onClick = { onSelectFocusMode(mode) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                                modifier = Modifier.weight(1f).testTag("cc_focus_${mode.name}")
                            ) {
                                Text(
                                    text = mode.title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Live Liquid Glass Frost Tuning + Set Default Launcher
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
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
private fun QuickPillTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.09f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else Color.White,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.onPrimary else Color.White,
                maxLines = 1
            )
        }
    }
}
