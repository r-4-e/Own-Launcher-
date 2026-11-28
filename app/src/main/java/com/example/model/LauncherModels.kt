package com.example.model

import androidx.compose.ui.graphics.ImageBitmap

enum class OsBlendPreset(val title: String, val subtitle: String) {
    HYBRID_FUSION("Hybrid Fusion", "iOS 26 Liquid Glass + Android 16 Expressive"),
    LIQUID_GLASS("iOS 26 Glass", "Refractive frosted surfaces & squircle depth"),
    MATERIAL_EXPRESSIVE("Android 16 M3", "Dynamic tonal pills & expressive geometry")
}

enum class WallpaperPreset(val title: String) {
    AURORA_GLASS("Aurora Glass"),
    OBSIDIAN_PRISM("Obsidian Prism"),
    SOLAR_SILK("Solar Silk"),
    CUSTOM_PHOTO("Custom Photo")
}

enum class IconShapeStyle(val title: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    PEBBLE("Pebble"),
    ROUNDED_SQUARE("Soft Square")
}

enum class IconVisualStyle(val title: String) {
    ORIGINAL("Original"),
    LIQUID_GLASS("Liquid Glass"),
    MONOCHROME_TONAL("Material Tonal")
}

enum class IconSizeOption(val title: String, val sizeDp: Int) {
    COMPACT("Compact", 50),
    STANDARD("Standard", 58),
    LARGE("Large", 66)
}

enum class ClockStyle(val title: String) {
    MODERN_GEOMETRIC("Geometric"),
    EDITORIAL_SERIF("Editorial Serif"),
    BOLD_EXPRESSIVE("Expressive")
}

enum class AccentTheme(val title: String) {
    AURORA_CYAN("Aurora"),
    SAPPHIRE_BLUE("Sapphire"),
    SOLAR_CORAL("Coral"),
    EMERALD_MINT("Emerald"),
    ELECTRIC_VIOLET("Violet"),
    OBSIDIAN_MONO("Mono"),
    DYNAMIC_SYSTEM("Dynamic")
}

enum class FocusMode(val title: String, val tagline: String) {
    PERSONAL("Personal", "All apps & balanced glass"),
    WORK("Work", "Productivity forward"),
    DEEP_FOCUS("Deep Focus", "Minimal distractions"),
    SLEEP("Wind Down", "Dimmed calm palette")
}

enum class GestureAction(val title: String) {
    CONTROL_CENTER("Control Center"),
    SPOTLIGHT_SEARCH("Spotlight Search"),
    APP_DRAWER("App Drawer"),
    TOGGLE_FOCUS("Cycle Focus Mode"),
    CUSTOMIZATION_STUDIO("System Studio")
}

enum class AppCategory(val title: String) {
    SOCIAL("Social & Comms"),
    PRODUCTIVITY("Productivity"),
    MEDIA("Media & Fun"),
    CREATIVITY("Photo & Design"),
    UTILITIES("Utilities"),
    SYSTEM("System")
}

data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val customLabel: String? = null,
    val category: AppCategory,
    val isSystemApp: Boolean = false
) {
    val displayName: String get() = customLabel?.takeIf { it.isNotBlank() } ?: label
    val key: String get() = packageName
}

data class DeviceTelemetry(
    val batteryPercent: Int = 84,
    val isCharging: Boolean = false,
    val storageUsedGb: Float = 42.5f,
    val storageTotalGb: Float = 128f,
    val isNetworkOnline: Boolean = true,
    val networkLabel: String = "Wi-Fi",
    val mediaVolume: Int = 7,
    val mediaMaxVolume: Int = 15,
    val torchAvailable: Boolean = false,
    val torchEnabled: Boolean = false
)

data class LauncherConfig(
    val blendPreset: OsBlendPreset = OsBlendPreset.HYBRID_FUSION,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.AURORA_GLASS,
    val customWallpaperPath: String? = null,
    val wallpaperBlurDp: Float = 0f,
    val wallpaperDimAlpha: Float = 0.16f,
    val wallpaperParallax: Boolean = true,
    val glassIntensity: Float = 0.65f,
    val specularBorders: Boolean = true,
    val gridColumns: Int = 4,
    val iconShape: IconShapeStyle = IconShapeStyle.SQUIRCLE,
    val iconVisualStyle: IconVisualStyle = IconVisualStyle.ORIGINAL,
    val iconSize: IconSizeOption = IconSizeOption.STANDARD,
    val showAppLabels: Boolean = true,
    val showDock: Boolean = true,
    val dockFloatingGlass: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.BOLD_EXPRESSIVE,
    val use24HourClock: Boolean = false,
    val showDynamicIsland: Boolean = true,
    val accentTheme: AccentTheme = AccentTheme.AURORA_CYAN,
    val activeFocusMode: FocusMode = FocusMode.PERSONAL,
    val swipeDownAction: GestureAction = GestureAction.SPOTLIGHT_SEARCH,
    val doubleTapAction: GestureAction = GestureAction.TOGGLE_FOCUS,
    val hapticsEnabled: Boolean = true,
    val screenBrightness: Float = -1f, // -1f = system default
    val pinnedHomePackages: List<String> = emptyList(),
    val dockPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val customLabels: Map<String, String> = emptyMap(),
    val quickNote: String = "Tap to jot a quick focus note or reminder…"
)

enum class StudioTab(val title: String) {
    PRESETS("Presets"),
    GLASS_WALL("Wallpaper"),
    ICONS_GRID("Icons & Grid"),
    CLOCK_ISLAND("Clock & Island"),
    GESTURES_APPS("Gestures")
}

data class FocusTimerState(
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val mediaPlaying: Boolean = false,
    val trackTitle: String = "Ambient Glass",
    val trackArtist: String = "Spatial Focus Mix"
)

data class LauncherUiState(
    val config: LauncherConfig = LauncherConfig(),
    val allApps: List<AppEntry> = emptyList(),
    val appIcons: Map<String, ImageBitmap> = emptyMap(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val timerState: FocusTimerState = FocusTimerState(),
    val isLoadingApps: Boolean = true,
    val isIslandExpanded: Boolean = false,
    val showAppDrawer: Boolean = false,
    val showControlCenter: Boolean = false,
    val showSpotlight: Boolean = false,
    val showCustomizationStudio: Boolean = false,
    val studioTab: StudioTab = StudioTab.PRESETS,
    val searchQuery: String = "",
    val selectedDrawerCategory: AppCategory? = null,
    val contextMenuApp: AppEntry? = null,
    val renameTargetApp: AppEntry? = null,
    val isHomeEditMode: Boolean = false,
    val statusBannerMessage: String? = null
)
