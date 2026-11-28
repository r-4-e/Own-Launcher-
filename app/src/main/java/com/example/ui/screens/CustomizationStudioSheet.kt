package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccentTheme
import com.example.model.AppEntry
import com.example.model.ClockStyle
import com.example.model.GestureAction
import com.example.model.IconShapeStyle
import com.example.model.IconSizeOption
import com.example.model.IconVisualStyle
import com.example.model.LauncherConfig
import com.example.model.LauncherUiState
import com.example.model.OsBlendPreset
import com.example.model.StudioTab
import com.example.model.WallpaperPreset
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.resolveIconShape
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianMono
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizationStudioSheet(
    uiState: LauncherUiState,
    onSelectTab: (StudioTab) -> Unit,
    onApplyPreset: (OsBlendPreset) -> Unit,
    onUpdateConfig: ((LauncherConfig) -> LauncherConfig) -> Unit,
    onCustomWallpaperPicked: (Uri) -> Unit,
    onUnhideApp: (AppEntry) -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onCustomWallpaperPicked(uri)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xE6060912))
            .padding(top = statusTop + 8.dp, bottom = navBottom)
            .testTag("customization_studio_sheet"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "System Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Deep iOS 26 + Android 16 engine tuning",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("studio_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close System Studio", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live Mini Preview Banner
            StudioLivePreviewCard(config = config)

            Spacer(modifier = Modifier.height(12.dp))

            // Segmented Studio Tabs
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(StudioTab.entries) { tab ->
                    val selected = tab == uiState.studioTab
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        label = { Text(tab.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            labelColor = Color.White.copy(alpha = 0.85f)
                        ),
                        shape = CircleShape,
                        modifier = Modifier.testTag("studio_tab_${tab.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tab Body
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                when (uiState.studioTab) {
                    StudioTab.PRESETS -> {
                        item {
                            StudioSectionCard(config = config, title = "OS Hybrid Blend") {
                                OsBlendPreset.entries.forEach { preset ->
                                    val selected = config.blendPreset == preset
                                    Surface(
                                        onClick = { onApplyPreset(preset) },
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.06f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("studio_preset_${preset.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(preset.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                                Text(preset.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.72f))
                                            }
                                            if (selected) {
                                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "System Accent Palette") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AccentTheme.entries.forEach { accent ->
                                        val swatchColor = when (accent) {
                                            AccentTheme.AURORA_CYAN -> AuroraCyan
                                            AccentTheme.SAPPHIRE_BLUE -> SapphireBlue
                                            AccentTheme.SOLAR_CORAL -> SolarCoral
                                            AccentTheme.EMERALD_MINT -> EmeraldMint
                                            AccentTheme.ELECTRIC_VIOLET -> ElectricViolet
                                            AccentTheme.OBSIDIAN_MONO -> ObsidianMono
                                            AccentTheme.DYNAMIC_SYSTEM -> MaterialTheme.colorScheme.primary
                                        }
                                        val selected = config.accentTheme == accent
                                        Surface(
                                            onClick = { onUpdateConfig { it.copy(accentTheme = accent) } },
                                            shape = CircleShape,
                                            color = if (selected) swatchColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.07f),
                                            modifier = Modifier.testTag("studio_accent_${accent.name}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .background(swatchColor)
                                                )
                                                Text(accent.title, style = MaterialTheme.typography.labelMedium, color = Color.White)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            FilledTonalButton(
                                onClick = onOpenDefaultLauncher,
                                modifier = Modifier.fillMaxWidth().testTag("studio_default_launcher")
                            ) {
                                Icon(Icons.Rounded.Home, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Set Aether as Default Home Launcher")
                            }
                        }
                    }

                    StudioTab.GLASS_WALL -> {
                        item {
                            StudioSectionCard(config = config, title = "Wallpaper Canvas") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        WallpaperPreset.AURORA_GLASS,
                                        WallpaperPreset.OBSIDIAN_PRISM,
                                        WallpaperPreset.SOLAR_SILK
                                    ).forEach { wp ->
                                        val selected = config.wallpaperPreset == wp
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onUpdateConfig { it.copy(wallpaperPreset = wp) } },
                                            label = { Text(wp.title) },
                                            shape = CircleShape
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.testTag("studio_pick_photo_button")
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Choose Photo")
                                    }
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Glass & Depth Engine") {
                                StudioSliderRow(
                                    label = "Liquid Glass Frost",
                                    valueText = "${(config.glassIntensity * 100).toInt()}%",
                                    value = config.glassIntensity,
                                    range = 0.15f..1f,
                                    onValueChange = { v -> onUpdateConfig { it.copy(glassIntensity = v) } }
                                )
                                StudioSliderRow(
                                    label = "Wallpaper Blur",
                                    valueText = "${config.wallpaperBlurDp.toInt()} dp",
                                    value = config.wallpaperBlurDp,
                                    range = 0f..24f,
                                    onValueChange = { v -> onUpdateConfig { it.copy(wallpaperBlurDp = v) } }
                                )
                                StudioSliderRow(
                                    label = "Backdrop Dimming",
                                    valueText = "${(config.wallpaperDimAlpha * 100).toInt()}%",
                                    value = config.wallpaperDimAlpha,
                                    range = 0f..0.55f,
                                    onValueChange = { v -> onUpdateConfig { it.copy(wallpaperDimAlpha = v) } }
                                )
                                StudioToggleRow(
                                    title = "Specular Glass Borders",
                                    subtitle = "iOS 26 reflective edge highlights",
                                    checked = config.specularBorders,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(specularBorders = c) } }
                                )
                                StudioToggleRow(
                                    title = "Wallpaper Parallax Shift",
                                    subtitle = "Subtle horizontal depth motion across pages",
                                    checked = config.wallpaperParallax,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(wallpaperParallax = c) } }
                                )
                            }
                        }
                    }

                    StudioTab.ICONS_GRID -> {
                        item {
                            StudioSectionCard(config = config, title = "Icon Shape & Aesthetic") {
                                Text("Icon Geometry", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconShapeStyle.entries.forEach { shapeStyle ->
                                        FilterChip(
                                            selected = config.iconShape == shapeStyle,
                                            onClick = { onUpdateConfig { it.copy(iconShape = shapeStyle) } },
                                            label = { Text(shapeStyle.title) },
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("studio_shape_${shapeStyle.name}")
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Icon Rendering", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconVisualStyle.entries.forEach { vis ->
                                        FilterChip(
                                            selected = config.iconVisualStyle == vis,
                                            onClick = { onUpdateConfig { it.copy(iconVisualStyle = vis) } },
                                            label = { Text(vis.title) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Icon Size", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconSizeOption.entries.forEach { sizeOpt ->
                                        FilterChip(
                                            selected = config.iconSize == sizeOpt,
                                            onClick = { onUpdateConfig { it.copy(iconSize = sizeOpt) } },
                                            label = { Text(sizeOpt.title) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Grid & Floating Dock") {
                                Text("Home & Drawer Columns", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(4, 5).forEach { cols ->
                                        FilterChip(
                                            selected = config.gridColumns == cols,
                                            onClick = { onUpdateConfig { it.copy(gridColumns = cols) } },
                                            label = { Text("$cols Columns") },
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("studio_cols_$cols")
                                        )
                                    }
                                }
                                StudioToggleRow(
                                    title = "Show App Labels",
                                    subtitle = "Display app titles beneath home & drawer icons",
                                    checked = config.showAppLabels,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(showAppLabels = c) } }
                                )
                                StudioToggleRow(
                                    title = "Show Bottom Dock",
                                    subtitle = "Pin up to 5 favorite apps on the dock",
                                    checked = config.showDock,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(showDock = c) } }
                                )
                                StudioToggleRow(
                                    title = "Floating Glass Dock",
                                    subtitle = "Wrap dock inside an iOS 26 frosted capsule",
                                    checked = config.dockFloatingGlass,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(dockFloatingGlass = c) } }
                                )
                            }
                        }
                    }

                    StudioTab.CLOCK_ISLAND -> {
                        item {
                            StudioSectionCard(config = config, title = "Hero Depth Clock") {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ClockStyle.entries.forEach { cs ->
                                        FilterChip(
                                            selected = config.clockStyle == cs,
                                            onClick = { onUpdateConfig { it.copy(clockStyle = cs) } },
                                            label = { Text(cs.title) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                                StudioToggleRow(
                                    title = "24-Hour Format",
                                    subtitle = "Display 24-hour time in status bar and hero clock",
                                    checked = config.use24HourClock,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(use24HourClock = c) } }
                                )
                                StudioToggleRow(
                                    title = "Dynamic Island & Live Activities",
                                    subtitle = "Show interactive top Focus, Timer & Audio pill",
                                    checked = config.showDynamicIsland,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(showDynamicIsland = c) } }
                                )
                            }
                        }
                    }

                    StudioTab.GESTURES_APPS -> {
                        item {
                            StudioSectionCard(config = config, title = "Gesture Navigation") {
                                Text("Swipe Down (Left / Center)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GestureAction.entries.forEach { action ->
                                        FilterChip(
                                            selected = config.swipeDownAction == action,
                                            onClick = { onUpdateConfig { it.copy(swipeDownAction = action) } },
                                            label = { Text(action.title) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Double-Tap Home Wallpaper", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GestureAction.entries.forEach { action ->
                                        FilterChip(
                                            selected = config.doubleTapAction == action,
                                            onClick = { onUpdateConfig { it.copy(doubleTapAction = action) } },
                                            label = { Text(action.title) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                                StudioToggleRow(
                                    title = "Tactile Haptics",
                                    subtitle = "Subtle haptic response on app taps and long-press",
                                    checked = config.hapticsEnabled,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(hapticsEnabled = c) } }
                                )
                            }
                        }

                        item {
                            val hiddenApps = uiState.allApps.filter { it.packageName in config.hiddenPackages }
                            StudioSectionCard(config = config, title = "Hidden Apps (${hiddenApps.size})") {
                                if (hiddenApps.isEmpty()) {
                                    Text(
                                        text = "No hidden apps. Long-press any app to hide it from the drawer.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                } else {
                                    hiddenApps.forEach { app ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(app.displayName, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                                            FilledTonalButton(onClick = { onUnhideApp(app) }) {
                                                Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text("Restore")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioLivePreviewCard(config: LauncherConfig) {
    val clockFont = when (config.clockStyle) {
        ClockStyle.EDITORIAL_SERIF -> PlayfairDisplayFamily
        ClockStyle.MODERN_GEOMETRIC -> PlusJakartaSansFamily
        ClockStyle.BOLD_EXPRESSIVE -> SpaceGroteskFamily
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(26.dp))
            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(26.dp))
    ) {
        WallpaperBackdrop(config = config, parallaxProgress = 0f)
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (config.use24HourClock) "13:46" else "1:46",
                    fontFamily = clockFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    color = Color.White
                )
                Text(
                    text = "${config.blendPreset.title} • ${config.iconShape.title}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LiquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val previewShape = resolveIconShape(config.iconShape)
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(previewShape)
                                .background(
                                    when (idx) {
                                        0 -> MaterialTheme.colorScheme.primary
                                        1 -> MaterialTheme.colorScheme.secondary
                                        else -> Color.White.copy(alpha = 0.28f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSectionCard(
    config: LauncherConfig,
    title: String,
    content: @Composable () -> Unit
) {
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
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            content()
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            )
        )
    }
}

@Composable
private fun StudioToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.65f))
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
