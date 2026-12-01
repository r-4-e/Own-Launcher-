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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ui.components.SetLockPasscodeDialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccentTheme
import com.example.model.AestheticThemePack
import com.example.model.AppEntry
import com.example.model.CalendarWidgetStyle
import com.example.model.ClockColorStyle
import com.example.model.ClockStyle
import com.example.model.CuratedArtwork
import com.example.model.CustomPhotoWidget
import com.example.model.GestureAction
import com.example.model.GlassTintEffect
import com.example.model.HomeWidgetPreset
import com.example.model.IconShapeStyle
import com.example.model.IconSizeOption
import com.example.model.IconVisualStyle
import com.example.model.LauncherConfig
import com.example.model.LauncherUiState
import com.example.model.LockNotificationStyle
import com.example.model.LockWallpaperPreset
import com.example.model.OsBlendPreset
import com.example.model.PhotoWidgetFrameStyle
import com.example.model.StudioTab
import com.example.model.WallpaperPreset
import com.example.ui.components.CustomPhotoWidgetCard
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.resolveIconShape
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.CrimsonVelvet
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianMono
import com.example.ui.theme.OchreAmber
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.SepiaBronze
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizationStudioSheet(
    uiState: LauncherUiState,
    onSelectTab: (StudioTab) -> Unit,
    onApplyThemePack: (AestheticThemePack) -> Unit,
    onApplyPreset: (OsBlendPreset) -> Unit,
    onUpdateConfig: ((LauncherConfig) -> LauncherConfig) -> Unit,
    onCustomWallpaperPicked: (Uri) -> Unit,
    onCustomWidgetPhotoPicked: (Uri) -> Unit,
    onOpenAddWidget: (CustomPhotoWidget?) -> Unit,
    onCreateNewWidgetPage: () -> Unit,
    onRemoveCustomWidget: (String) -> Unit,
    onRemoveHostedWidget: (Int) -> Unit = {},
    onSetAlwaysOnOverlay: (Boolean) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onSyncSystemWallpaper: () -> Unit,
    onSyncLockWallpaper: () -> Unit = {},
    onCustomLockPhotoPicked: (Uri) -> Unit = {},
    onRebuildFolders: () -> Unit,
    onScatterAllApps: () -> Unit = {},
    onUnhideApp: (AppEntry) -> Unit,
    onOpenLockScreen: () -> Unit,
    onSetDefaultLockScreen: (Boolean) -> Unit = {},
    onOpenSecuritySettings: () -> Unit = {},
    onSetLockPasscode: (String, Int) -> Unit = { _, _ -> },
    onDisableLockPasscode: () -> Unit = {},
    onSetLockFingerprint: (Boolean) -> Unit = {},
    onOpenDefaultLauncher: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    var showSetPasscodeDialog by remember { mutableStateOf(false) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onCustomWallpaperPicked(uri)
    }

    val widgetPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onCustomWidgetPhotoPicked(uri)
    }

    val lockPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onCustomLockPhotoPicked(uri)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Aether Launcher", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "Orion OS 6 × iOS 26 Liquid Glass Controls",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("studio_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "View Home Screen", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            StudioLivePreviewCard(config = config)

            Spacer(modifier = Modifier.height(12.dp))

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

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                when (uiState.studioTab) {
                    StudioTab.PRESETS -> {
                        item {
                            StudioSectionCard(config = config, title = "Home Launcher Setup") {
                                Text(
                                    text = if (uiState.isDefaultLauncher) {
                                        "Aether is active as your default phone Home launcher."
                                    } else {
                                        "Replace your stock launcher with Aether's iOS 26 + Orion OS 6 experience."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onOpenDefaultLauncher,
                                        modifier = Modifier.weight(1f).testTag("studio_default_launcher")
                                    ) {
                                        Icon(Icons.Rounded.Home, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            if (uiState.isDefaultLauncher) "Default Active ✓"
                                            else "Make Default Home"
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.testTag("studio_open_home_button")
                                    ) {
                                        Text("Home Screen")
                                    }
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Visual Effects & Motion") {
                                StudioToggleRow(
                                    title = "Enable Liquid Glass",
                                    subtitle = "Refractive frosted cards, dock & folder panels",
                                    checked = config.liquidGlassEnabled,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(liquidGlassEnabled = c) } }
                                )
                                if (config.liquidGlassEnabled) {
                                    StudioSliderRow(
                                        label = "Liquid Glass Frost",
                                        valueText = "${(config.glassIntensity * 100).toInt()}%",
                                        value = config.glassIntensity,
                                        range = 0.15f..1f,
                                        onValueChange = { v -> onUpdateConfig { it.copy(glassIntensity = v) } }
                                    )
                                }
                                StudioToggleRow(
                                    title = "Smooth Animations",
                                    subtitle = "Spring icon bounce, pager depth & folder motion",
                                    checked = config.animationsEnabled,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(animationsEnabled = c) } }
                                )
                                StudioToggleRow(
                                    title = "Blur Effect",
                                    subtitle = "Frosted backdrop blur on overlays & wallpaper",
                                    checked = config.blurEnabled,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(blurEnabled = c) } }
                                )
                                if (config.blurEnabled) {
                                    StudioSliderRow(
                                        label = "Home Wallpaper Blur",
                                        valueText = "${config.wallpaperBlurDp.toInt()} dp",
                                        value = config.wallpaperBlurDp,
                                        range = 0f..24f,
                                        onValueChange = { v -> onUpdateConfig { it.copy(wallpaperBlurDp = v) } }
                                    )
                                }
                                StudioToggleRow(
                                    title = "Blue Glass Effect",
                                    subtitle = "Apply chromatic glass tint & luminous rim glow",
                                    checked = config.blueGlassEffect,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(blueGlassEffect = c) } }
                                )
                                if (config.blueGlassEffect) {
                                    Text("Glass Tint Spectrum", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        GlassTintEffect.entries.forEach { tint ->
                                            FilterChip(
                                                selected = config.glassTintEffect == tint,
                                                onClick = { onUpdateConfig { it.copy(glassTintEffect = tint) } },
                                                label = { Text(tint.title) },
                                                shape = CircleShape,
                                                modifier = Modifier.testTag("studio_glass_tint_${tint.name}")
                                            )
                                        }
                                    }
                                }
                                StudioToggleRow(
                                    title = "Specular Edge Highlights",
                                    subtitle = "Crisp iOS 26 rim reflections on glass tiles",
                                    checked = config.specularBorders,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(specularBorders = c) } }
                                )
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "AssistiveTouch & Live Media") {
                                StudioToggleRow(
                                    title = "iOS AssistiveTouch Orb",
                                    subtitle = "Floating orb to open Control Center, Smart Search, Lock Screen & Widget pages",
                                    checked = config.assistiveTouchEnabled,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(assistiveTouchEnabled = c) } }
                                )
                                StudioToggleRow(
                                    title = "Show AssistiveTouch Over Other Apps",
                                    subtitle = if (uiState.liveActivity.hasOverlayPermission) {
                                        "Overlay permission granted • floats across the OS"
                                    } else {
                                        "Requires Display Over Other Apps permission"
                                    },
                                    checked = config.alwaysOnOverlayEnabled,
                                    onCheckedChange = onSetAlwaysOnOverlay
                                )
                                FilledTonalButton(
                                    onClick = onOpenNotificationAccess,
                                    modifier = Modifier.fillMaxWidth().testTag("studio_notification_access_button")
                                ) {
                                    Text(
                                        if (uiState.liveActivity.hasNotificationAccess) {
                                            "Notification Badges & Media Sync Active ✓"
                                        } else {
                                            "Enable Notification Access (Badges & Media)"
                                        }
                                    )
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Home Layout, Badges & Folders") {
                                StudioToggleRow(
                                    title = "Notification Count Bubbles",
                                    subtitle = "Show iOS red unread notification counts on icons & folders",
                                    checked = config.showNotificationBadges,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(showNotificationBadges = c) } }
                                )
                                StudioToggleRow(
                                    title = "Home Bottom Search Pill",
                                    subtitle = "Show compact Search pill above the bottom dock",
                                    checked = config.showHomeSearchBar,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(showHomeSearchBar = c) } }
                                )
                                StudioToggleRow(
                                    title = "Essential Home Folders",
                                    subtitle = "Keep only Google, Daily Use & Games in folders; scatter rest across pages",
                                    checked = config.autoGroupHomeFolders,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(autoGroupHomeFolders = c) } }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = onRebuildFolders,
                                        modifier = Modifier.weight(1f).testTag("studio_rebuild_folders_button")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Essential Folders")
                                    }
                                    FilledTonalButton(
                                        onClick = onScatterAllApps,
                                        modifier = Modifier.weight(1f).testTag("studio_scatter_apps_button")
                                    ) {
                                        Text("Scatter All Apps")
                                    }
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Curated Aesthetic Packs") {
                                AestheticThemePack.entries.forEach { pack ->
                                    val selected = config.activeThemePack == pack
                                    Surface(
                                        onClick = { onApplyThemePack(pack) },
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.06f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("studio_theme_pack_${pack.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pack.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                                Text(pack.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.72f))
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
                            StudioSectionCard(config = config, title = "OS Architecture Blend") {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OsBlendPreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = config.blendPreset == preset,
                                            onClick = { onApplyPreset(preset) },
                                            label = { Text(preset.title) },
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("studio_preset_${preset.name}")
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Color Theme & Wallpaper Match") {
                                StudioToggleRow(
                                    title = "Auto-Detect from Wallpaper",
                                    subtitle = "Extract primary & secondary colors automatically from your current wallpaper",
                                    checked = config.autoMatchWallpaperColors,
                                    onCheckedChange = { enabled ->
                                        onUpdateConfig { it.copy(autoMatchWallpaperColors = enabled) }
                                    }
                                )
                                if (config.autoMatchWallpaperColors && config.extractedPrimaryColor != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    ) {
                                        Text(
                                            "Detected palette:",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White.copy(alpha = 0.72f)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(config.extractedPrimaryColor))
                                                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                        )
                                        config.extractedSecondaryColor?.let { sec ->
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(sec))
                                                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "Or pick any custom hue & color theme:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                var customHue by remember { mutableFloatStateOf(205f) }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Red, Color.Yellow, Color.Green,
                                                    Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                                )
                                            )
                                        )
                                )
                                Slider(
                                    value = customHue,
                                    onValueChange = { h ->
                                        customHue = h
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
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AccentTheme.entries.forEach { accent ->
                                        val swatchColor = when (accent) {
                                            AccentTheme.SEPIA_BRONZE -> SepiaBronze
                                            AccentTheme.CRIMSON_GOLD -> AntiqueGoldLight
                                            AccentTheme.OCHRE_AMBER -> OchreAmber
                                            AccentTheme.AURORA_CYAN -> AuroraCyan
                                            AccentTheme.SAPPHIRE_BLUE -> SapphireBlue
                                            AccentTheme.SOLAR_CORAL -> SolarCoral
                                            AccentTheme.EMERALD_MINT -> EmeraldMint
                                            AccentTheme.ELECTRIC_VIOLET -> ElectricViolet
                                            AccentTheme.OBSIDIAN_MONO -> ObsidianMono
                                            AccentTheme.DYNAMIC_SYSTEM -> MaterialTheme.colorScheme.primary
                                            AccentTheme.CUSTOM_SPECTRUM -> config.customAccentColor?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
                                        }
                                        val selected = !config.autoMatchWallpaperColors && config.accentTheme == accent
                                        Surface(
                                            onClick = {
                                                onUpdateConfig {
                                                    it.copy(
                                                        accentTheme = accent,
                                                        autoMatchWallpaperColors = false
                                                    )
                                                }
                                            },
                                            shape = CircleShape,
                                            color = if (selected) swatchColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.07f),
                                            modifier = Modifier.testTag("studio_accent_${accent.name}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(swatchColor))
                                                Text(accent.title, style = MaterialTheme.typography.labelMedium, color = Color.White)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    StudioTab.WIDGETS -> {
                        item {
                            val totalPlaced = config.customWidgets.size + config.hostedAppWidgets.size
                            StudioSectionCard(config = config, title = "Widget Studio ($totalPlaced placed)") {
                                Text(
                                    text = "Add Calendar, Weather, Clock, Checklist, Countdown, Quote, Moon, Media, Photos, or installed Android app widgets.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.75f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onOpenAddWidget(null) },
                                        modifier = Modifier.weight(1f).testTag("studio_add_custom_widget_button")
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Add Widget")
                                    }
                                    FilledTonalButton(
                                        onClick = onCreateNewWidgetPage,
                                        modifier = Modifier.weight(1f).testTag("studio_new_widget_page_button")
                                    ) {
                                        Text("+ New Widget Page")
                                    }
                                }

                                config.customWidgets.forEach { widget ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CustomPhotoWidgetCard(
                                            widget = widget,
                                            isEditMode = false,
                                            config = config,
                                            telemetry = uiState.telemetry,
                                            onClick = { onOpenAddWidget(widget) },
                                            onRemove = { onRemoveCustomWidget(widget.id) },
                                            modifier = Modifier.size(56.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = widget.customTitle.ifBlank {
                                                    widget.caption.ifBlank { widget.widgetType.title }
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Page ${widget.pageIndex + 1} • ${widget.widgetType.title} • ${widget.surfaceStyle.title}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = { onOpenAddWidget(widget) }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit widget", tint = Color.White)
                                        }
                                        IconButton(onClick = { onRemoveCustomWidget(widget.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove widget", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }

                                config.hostedAppWidgets.forEach { hosted ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(hosted.label, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                            Text(
                                                text = "Page ${hosted.pageIndex + 1} • Android App Widget • ${hosted.sizeSpan.title}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = { onRemoveHostedWidget(hosted.appWidgetId) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove system widget", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Home Widget Suite") {
                                StudioToggleRow(
                                    title = "Show Aesthetic Home Widgets",
                                    subtitle = "Display artwork frames, calendar, battery ring & moon widgets on Home",
                                    checked = config.showHomeWidgets,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(showHomeWidgets = c) } }
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HomeWidgetPreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = config.homeWidgetPreset == preset,
                                            onClick = { onUpdateConfig { it.copy(homeWidgetPreset = preset, showHomeWidgets = true) } },
                                            label = { Text(preset.title) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Frame & Calendar Styling") {
                                Text("Photo Frame Geometry", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PhotoWidgetFrameStyle.entries.forEach { fs ->
                                        FilterChip(
                                            selected = config.photoWidgetFrameStyle == fs,
                                            onClick = { onUpdateConfig { it.copy(photoWidgetFrameStyle = fs) } },
                                            label = { Text(fs.title) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                                Text("Calendar Aesthetic", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CalendarWidgetStyle.entries.forEach { cs ->
                                        FilterChip(
                                            selected = config.calendarWidgetStyle == cs,
                                            onClick = { onUpdateConfig { it.copy(calendarWidgetStyle = cs) } },
                                            label = { Text(cs.title) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Curated Painting & Custom Photo") {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CuratedArtwork.entries.forEach { art ->
                                        FilterChip(
                                            selected = config.selectedArtwork == art && config.customWidgetPhotoPath == null,
                                            onClick = { onUpdateConfig { it.copy(selectedArtwork = art, customWidgetPhotoPath = null) } },
                                            label = { Text(art.title) },
                                            shape = CircleShape
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            widgetPhotoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Pick Widget Photo")
                                    }
                                }

                                OutlinedTextField(
                                    value = config.dailyQuote,
                                    onValueChange = { q -> onUpdateConfig { it.copy(dailyQuote = q) } },
                                    label = { Text("Parchment Daily Quote") },
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 2
                                )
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
                                    WallpaperPreset.entries.filter { it != WallpaperPreset.CUSTOM_PHOTO }.forEach { wp ->
                                        FilterChip(
                                            selected = config.wallpaperPreset == wp,
                                            onClick = { onUpdateConfig { it.copy(wallpaperPreset = wp) } },
                                            label = { Text(wp.title) },
                                            shape = CircleShape
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            wallpaperPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.testTag("studio_pick_photo_button")
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Choose Phone Photo")
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                OutlinedButton(
                                    onClick = onSyncSystemWallpaper,
                                    modifier = Modifier.fillMaxWidth().testTag("studio_sync_system_wallpaper")
                                ) {
                                    Icon(Icons.Rounded.Wallpaper, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Set as Android System Wallpaper")
                                }

                                StudioToggleRow(
                                    title = "Auto-Match Theme Colors",
                                    subtitle = "Sync accent colors automatically to this wallpaper",
                                    checked = config.autoMatchWallpaperColors,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(autoMatchWallpaperColors = c) } }
                                )
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Liquid Glass & Depth Engine") {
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
                                StudioSliderRow(
                                    label = "Glass Corner Roundness",
                                    valueText = "${config.glassCornerRadiusDp.toInt()} dp",
                                    value = config.glassCornerRadiusDp,
                                    range = 12f..36f,
                                    onValueChange = { v -> onUpdateConfig { it.copy(glassCornerRadiusDp = v) } }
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
                            StudioSectionCard(config = config, title = "Icon Shape, Size & iOS 18 Engine") {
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
                                StudioSliderRow(
                                    label = "Icon Corner Roundness",
                                    valueText = "${(config.iconCornerRadiusFraction * 100).toInt()}%",
                                    value = config.iconCornerRadiusFraction,
                                    range = 0.08f..0.50f,
                                    onValueChange = { r ->
                                        onUpdateConfig {
                                            it.copy(iconShape = IconShapeStyle.CUSTOM, iconCornerRadiusFraction = r)
                                        }
                                    }
                                )
                                Text("iOS 18 / 26 Icon Appearance", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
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
                                if (config.iconVisualStyle == IconVisualStyle.TINTED_MONOCHROME ||
                                    config.iconVisualStyle == IconVisualStyle.RADIANT_GLASS
                                ) {
                                    StudioSliderRow(
                                        label = "Icon Tint Strength",
                                        valueText = "${(config.iconTintStrength * 100).toInt()}%",
                                        value = config.iconTintStrength,
                                        range = 0.15f..1f,
                                        onValueChange = { s -> onUpdateConfig { it.copy(iconTintStrength = s) } }
                                    )
                                }
                                Text("Icon Size Presets & Fine Slider", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconSizeOption.entries.forEach { sizeOpt ->
                                        FilterChip(
                                            selected = kotlin.math.abs(config.iconCustomSizeDp - sizeOpt.sizeDp.toFloat()) <= 2f,
                                            onClick = {
                                                onUpdateConfig {
                                                    it.copy(iconSize = sizeOpt, iconCustomSizeDp = sizeOpt.sizeDp.toFloat())
                                                }
                                            },
                                            label = { Text(sizeOpt.title) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                                StudioSliderRow(
                                    label = "Exact Icon Size",
                                    valueText = "${config.iconCustomSizeDp.toInt()} dp",
                                    value = config.iconCustomSizeDp,
                                    range = 44f..72f,
                                    onValueChange = { s -> onUpdateConfig { it.copy(iconCustomSizeDp = s) } }
                                )
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Grid, Edit Jiggle & Floating Dock") {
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
                                    subtitle = "Turn off for the iOS 18 clean Large Icon look",
                                    checked = config.showAppLabels,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(showAppLabels = c) } }
                                )
                                StudioToggleRow(
                                    title = "iOS Icon Jiggle in Edit Mode",
                                    subtitle = "Subtle icon wobble when customizing Home screen",
                                    checked = config.jiggleOnEdit,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(jiggleOnEdit = c) } }
                                )
                                StudioToggleRow(
                                    title = "Show Bottom Dock",
                                    subtitle = "Pin favorite apps on bottom glass dock",
                                    checked = config.showDock,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(showDock = c) } }
                                )
                                if (config.showDock) {
                                    Text("Dock App Slots", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(3, 4, 5).forEach { count ->
                                            FilterChip(
                                                selected = config.dockIconCount == count,
                                                onClick = { onUpdateConfig { it.copy(dockIconCount = count) } },
                                                label = { Text("$count Apps") },
                                                shape = CircleShape
                                            )
                                        }
                                    }
                                    StudioToggleRow(
                                        title = "Dock App Library Folder Tile",
                                        subtitle = "Show 2x2 App Library shortcut inside the dock",
                                        checked = config.showDockLibraryTile,
                                        onCheckedChange = { c -> onUpdateConfig { it.copy(showDockLibraryTile = c) } }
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
                    }

                    StudioTab.CLOCK_LOCK -> {
                        item {
                            StudioSectionCard(config = config, title = "Home & Lock Screen Clock") {
                                StudioToggleRow(
                                    title = "Show Hero Home Clock",
                                    subtitle = "Display large editorial clock on Home Page 1",
                                    checked = config.showHomeClock,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(showHomeClock = c) } }
                                )
                                StudioToggleRow(
                                    title = "Show Date & Focus Pill",
                                    subtitle = "Show date, battery & active Focus pill beneath clock",
                                    checked = config.showAtAGlancePill,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(showAtAGlancePill = c) } }
                                )
                                if (config.showHomeClock) {
                                    StudioSliderRow(
                                        label = "Clock Size",
                                        valueText = "${config.homeClockSizeSp.toInt()} sp",
                                        value = config.homeClockSizeSp,
                                        range = 36f..86f,
                                        onValueChange = { sz -> onUpdateConfig { it.copy(homeClockSizeSp = sz) } }
                                    )
                                    Text("Clock Font Style", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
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
                                    Text("Clock Finish & Color", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ClockColorStyle.entries.forEach { ccs ->
                                            FilterChip(
                                                selected = config.clockColorStyle == ccs,
                                                onClick = { onUpdateConfig { it.copy(clockColorStyle = ccs) } },
                                                label = { Text(ccs.title) },
                                                shape = CircleShape
                                            )
                                        }
                                    }
                                }
                                StudioToggleRow(
                                    title = "24-Hour Format",
                                    subtitle = "Display 24-hour time across lock screen & home clock",
                                    checked = config.use24HourClock,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(use24HourClock = c) } }
                                )
                                FilledTonalButton(
                                    onClick = onOpenLockScreen,
                                    modifier = Modifier.fillMaxWidth().testTag("studio_preview_lock_screen")
                                ) {
                                    Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Preview iOS 26 Dynamic Lock Screen")
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "iOS 26 Dynamic Lock Screen") {
                                Text("Lock Screen Wallpaper", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LockWallpaperPreset.entries.filter { it != LockWallpaperPreset.CUSTOM_PHOTO }.forEach { preset ->
                                        FilterChip(
                                            selected = config.lockWallpaperPreset == preset,
                                            onClick = { onUpdateConfig { it.copy(lockWallpaperPreset = preset) } },
                                            label = { Text(preset.title) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            lockPhotoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Lock Photo")
                                    }
                                    FilledTonalButton(
                                        onClick = onSyncLockWallpaper,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Wallpaper, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Set Phone Lock")
                                    }
                                }
                                StudioSliderRow(
                                    label = "Liquid Glass Clock Stretch",
                                    valueText = String.format(java.util.Locale.US, "%.2fx", config.lockClockScale),
                                    value = config.lockClockScale,
                                    range = 1.00f..2.10f,
                                    onValueChange = { sc -> onUpdateConfig { it.copy(lockClockScale = sc) } }
                                )
                                StudioToggleRow(
                                    title = "Foreground Depth Effect",
                                    subtitle = "Layer foreground subject over lower stretched digits",
                                    checked = config.lockDepthEffect,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(lockDepthEffect = c) } }
                                )
                                StudioToggleRow(
                                    title = "Top Date Info Strip",
                                    subtitle = "Show status details alongside date above clock",
                                    checked = config.lockShowTopWidget,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(lockShowTopWidget = c) } }
                                )
                                StudioToggleRow(
                                    title = "Circular Lock Telemetry Rings",
                                    subtitle = "Optional battery, date & storage rings below clock",
                                    checked = config.lockShowBottomWidgets,
                                    onCheckedChange = { c -> onUpdateConfig { it.copy(lockShowBottomWidgets = c) } }
                                )
                                Text("Lock Notifications Style", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LockNotificationStyle.entries.forEach { nStyle ->
                                        FilterChip(
                                            selected = config.lockNotificationStyle == nStyle,
                                            onClick = { onUpdateConfig { it.copy(lockNotificationStyle = nStyle) } },
                                            label = { Text(nStyle.title) },
                                            shape = CircleShape
                                        )
                                    }
                                }
                                if (!uiState.liveActivity.hasNotificationAccess) {
                                    OutlinedButton(
                                        onClick = onOpenNotificationAccess,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Enable Notification Access for Live Alerts")
                                    }
                                }
                            }
                        }

                        item {
                            StudioSectionCard(config = config, title = "Default Lock Screen & Security") {
                                StudioToggleRow(
                                    title = "Set Aether as Default Lock Screen",
                                    subtitle = if (config.defaultLockScreenEnabled) {
                                        "Active on screen lock & wake (set Android screen lock to None for single lock)"
                                    } else {
                                        "Show Aether's iOS 26 lock screen automatically whenever you open your device"
                                    },
                                    checked = config.defaultLockScreenEnabled,
                                    onCheckedChange = onSetDefaultLockScreen
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { showSetPasscodeDialog = true },
                                        modifier = Modifier.weight(1f).testTag("studio_set_passcode_button")
                                    ) {
                                        Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            if (config.lockPasscodeEnabled) "Change ${config.lockPasscodeLength}-Digit PIN"
                                            else "Set Passcode"
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onOpenSecuritySettings,
                                        modifier = Modifier.weight(1f).testTag("studio_system_lock_settings")
                                    ) {
                                        Text("Phone Lock Settings")
                                    }
                                }
                                StudioToggleRow(
                                    title = "Fingerprint / Biometric Unlock",
                                    subtitle = "Unlock Aether Lock Screen with your device fingerprint sensor",
                                    checked = config.lockFingerprintEnabled,
                                    onCheckedChange = onSetLockFingerprint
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

    if (showSetPasscodeDialog) {
        SetLockPasscodeDialog(
            hasExistingPasscode = config.lockPasscodeEnabled,
            initialLength = config.lockPasscodeLength,
            onSavePasscode = onSetLockPasscode,
            onRemovePasscode = onDisableLockPasscode,
            onDismiss = { showSetPasscodeDialog = false }
        )
    }
}

@Composable
private fun StudioLivePreviewCard(config: LauncherConfig) {
    val clockFont = when (config.clockStyle) {
        ClockStyle.RENAISSANCE_ITALIC -> CormorantGaramondFamily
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
                    text = if (config.use24HourClock) "14:49" else "2:49",
                    fontFamily = clockFont,
                    fontWeight = FontWeight.Bold,
                    fontStyle = if (config.clockStyle == ClockStyle.RENAISSANCE_ITALIC) FontStyle.Italic else FontStyle.Normal,
                    fontSize = 36.sp,
                    color = Color.White
                )
                Text(
                    text = "${config.activeThemePack.title} • ${config.iconVisualStyle.title}",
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
                    val previewShape = resolveIconShape(config.iconShape, config.iconCornerRadiusFraction)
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
                            Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(16.dp))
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
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
