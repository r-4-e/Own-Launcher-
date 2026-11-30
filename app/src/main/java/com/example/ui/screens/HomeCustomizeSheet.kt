package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AccentTheme
import com.example.model.ClockColorStyle
import com.example.model.IconShapeStyle
import com.example.model.IconVisualStyle
import com.example.model.LauncherConfig
import com.example.ui.components.LiquidGlassSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeCustomizeSheet(
    config: LauncherConfig,
    hasNotificationAccess: Boolean = false,
    onUpdateConfig: ((LauncherConfig) -> LauncherConfig) -> Unit,
    onOpenNotificationAccess: () -> Unit = {},
    onScatterAllApps: () -> Unit = {},
    onOpenFullStudio: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var hue by remember { mutableFloatStateOf(200f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .padding(bottom = navBottom + 10.dp, start = 14.dp, end = 14.dp)
            .testTag("home_customize_sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(30.dp),
            glassIntensity = 0.88f,
            specularBorders = true,
            blendPreset = config.blendPreset,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Customize Home", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(
                            "iOS 18 / 26 live icons, badges & tint spectrum",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = onOpenFullStudio,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Text("Studio", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(15.dp))
                                Text("Done", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }

                Text("Icon Appearance", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconVisualStyle.entries.forEach { vis ->
                        FilterChip(
                            selected = config.iconVisualStyle == vis,
                            onClick = { onUpdateConfig { it.copy(iconVisualStyle = vis) } },
                            label = { Text(vis.title) },
                            shape = CircleShape,
                            modifier = Modifier.testTag("quick_icon_style_${vis.name}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = config.showAppLabels && config.iconCustomSizeDp <= 56f,
                        onClick = { onUpdateConfig { it.copy(showAppLabels = true, iconCustomSizeDp = 54f) } },
                        label = { Text("Small + Labels") },
                        shape = CircleShape
                    )
                    FilterChip(
                        selected = !config.showAppLabels && config.iconCustomSizeDp >= 60f,
                        onClick = { onUpdateConfig { it.copy(showAppLabels = false, iconCustomSizeDp = 64f) } },
                        label = { Text("iOS Large") },
                        shape = CircleShape
                    )
                }

                Text("Custom Color Spectrum", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Red,
                                    Color.Yellow,
                                    Color.Green,
                                    Color.Cyan,
                                    Color.Blue,
                                    Color.Magenta,
                                    Color.Red
                                )
                            )
                        )
                )
                Slider(
                    value = hue,
                    onValueChange = { h ->
                        hue = h
                        val argb = Color.hsl(h, 0.78f, 0.62f).toArgb().toLong() and 0xFFFFFFFFL
                        onUpdateConfig {
                            it.copy(
                                accentTheme = AccentTheme.CUSTOM_SPECTRUM,
                                customAccentColor = argb,
                                autoMatchWallpaperColors = false
                            )
                        }
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Icon Size (${config.iconCustomSizeDp.toInt()}dp)", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        Slider(
                            value = config.iconCustomSizeDp,
                            onValueChange = { s -> onUpdateConfig { it.copy(iconCustomSizeDp = s) } },
                            valueRange = 44f..72f
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Corner Round (${(config.iconCornerRadiusFraction * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        Slider(
                            value = config.iconCornerRadiusFraction,
                            onValueChange = { r ->
                                onUpdateConfig {
                                    it.copy(iconShape = IconShapeStyle.CUSTOM, iconCornerRadiusFraction = r)
                                }
                            },
                            valueRange = 0.08f..0.50f
                        )
                    }
                }

                // Notification Count Bubbles + Home Search Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Notification Count Bubbles", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Text(
                            text = if (hasNotificationAccess) "Live red count badges active" else "Tap Grant Access for app unread counts",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                    Switch(
                        checked = config.showNotificationBadges,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(showNotificationBadges = c) } },
                        modifier = Modifier.testTag("quick_notification_badges_switch")
                    )
                }

                if (config.showNotificationBadges && !hasNotificationAccess) {
                    FilledTonalButton(
                        onClick = onOpenNotificationAccess,
                        modifier = Modifier.fillMaxWidth().testTag("quick_grant_notification_access")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                        Text("  Grant Notification Access for Red Badges")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Home Bottom Search Pill", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    Switch(
                        checked = config.showHomeSearchBar,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(showHomeSearchBar = c) } },
                        modifier = Modifier.testTag("quick_home_search_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Legacy Hero Top Clock", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    Switch(
                        checked = config.showHomeClock,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(showHomeClock = c) } }
                    )
                }

                if (config.showHomeClock) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClockColorStyle.entries.forEach { cs ->
                            FilterChip(
                                selected = config.clockColorStyle == cs,
                                onClick = { onUpdateConfig { it.copy(clockColorStyle = cs) } },
                                label = { Text(cs.title) },
                                shape = CircleShape
                            )
                        }
                    }
                }

                FilledTonalButton(
                    onClick = onScatterAllApps,
                    modifier = Modifier.fillMaxWidth().testTag("quick_scatter_all_apps")
                ) {
                    Text("Scatter All Apps Across Home (No Folders)")
                }
            }
        }
    }
}
