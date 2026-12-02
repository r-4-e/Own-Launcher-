package com.example.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import java.util.UUID

enum class OsBlendPreset(val title: String, val subtitle: String) {
    HYBRID_FUSION("Hybrid Fusion", "iOS 26 Liquid Glass + Android 16 Expressive"),
    LIQUID_GLASS("iOS 26 Glass", "Refractive frosted surfaces & squircle depth"),
    MATERIAL_EXPRESSIVE("Android 16 M3", "Dynamic tonal pills & expressive geometry")
}

enum class AestheticThemePack(val title: String, val subtitle: String) {
    ORIGIN_IOS_FUSION("Orion 6 × iOS 26", "Vivid liquid glass, full-color squircles & Smart Search"),
    SEPIA_RENAISSANCE("Sepia Renaissance", "Clear glass widgets, lunar card & warm bronze oil art"),
    CRIMSON_VELVET("Crimson Velvet", "Dark damask, gilded gold frames & parchment serif"),
    OCHRE_FRESCO("Ochre Fresco", "Baroque ceiling art, scalloped flower frames & amber tint"),
    AURORA_GLASS("Aurora Glass", "iOS 26 iridescent cyan glass & spatial depth"),
    MATERIAL_EXPRESSIVE("Material Expressive", "Android 16 tonal pill surfaces & dynamic colors")
}

enum class WallpaperPreset(val title: String) {
    SEPIA_RENAISSANCE("Sepia Bronze"),
    CRIMSON_VELVET("Crimson Velvet"),
    OCHRE_FRESCO("Ochre Fresco"),
    AURORA_GLASS("Aurora Glass"),
    OBSIDIAN_PRISM("Obsidian Prism"),
    SOLAR_SILK("Solar Silk"),
    CUSTOM_PHOTO("Custom Photo")
}

enum class LockWallpaperPreset(val title: String) {
    CREATION_HANDS("Creation Hands"),
    ANGEL_ASCENSION("Ascension Angel"),
    MATCH_HOME("Match Home"),
    AURORA_GLASS("Aurora Waves"),
    OBSIDIAN_PRISM("Obsidian Waves"),
    SEPIA_RENAISSANCE("Sepia Bronze"),
    CRIMSON_VELVET("Crimson Velvet"),
    OCHRE_FRESCO("Ochre Fresco"),
    CUSTOM_PHOTO("Custom Photo")
}

enum class LockNotificationStyle(val title: String) {
    STACK("Stack"),
    LIST("List"),
    COUNT("Count")
}

enum class CuratedArtwork(val title: String) {
    OPHELIA("Ophelia"),
    CREATION_HANDS("Creation"),
    SUNBEAMS("Sunbeams"),
    CRIMSON_SWANS("Velvet Swans"),
    GILDED_ROSES("Crimson Roses"),
    GILDED_LANDSCAPE("Pastoral"),
    FRESCO_CLOUDS("Heavenly Clouds"),
    BAROQUE_ANGEL("Baroque Embrace")
}

enum class PhotoWidgetFrameStyle(val title: String) {
    FROSTED_CARD("Clear Glass"),
    GILDED_GOLD("Gilded Frame"),
    SCALLOPED_FLOWER("Flower Scallop"),
    CAPSULE_PILL("Expressive Pill")
}

enum class HomeWidgetType(val title: String, val subtitle: String) {
    CALENDAR("Calendar", "Monthly grid, today date & agenda"),
    WEATHER("Weather", "Live-style conditions & city"),
    CLOCK("Clock", "Analog, digital or world time"),
    BATTERY("Battery", "Power ring & storage telemetry"),
    PHOTO("Photo Frame", "Personal photo or curated art"),
    NOTES("Checklist", "Interactive notes & tasks"),
    COUNTDOWN("Countdown", "Days left to your special date"),
    QUOTE("Quote", "Editorial serif or glass mantra"),
    MOON_PHASE("Moon Phase", "Lunar cycle & illumination"),
    MEDIA_FOCUS("Media & Focus", "Now playing & Pomodoro timer")
}

enum class WidgetSurfaceStyle(val title: String) {
    CLEAR_GLASS("iOS 26 Clear"),
    DARK_FROST("Dark Frost"),
    TINTED_GLASS("Color Tinted"),
    VINTAGE_PARCHMENT("Parchment"),
    GILDED_GOLD("Gilded Gold"),
    SCALLOPED_FLOWER("Flower Scallop"),
    CAPSULE_PILL("Expressive Pill")
}

enum class ClockWidgetVariant(val title: String) {
    STACKED_BOLD("Stacked 23/14"),
    ANALOG_DIAL("Analog Dial"),
    DIGITAL_GLASS("Digital Clean"),
    EDITORIAL_SERIF("Editorial")
}

enum class WidgetSizeSpan(val title: String, val spanCols: Int, val spanRows: Int) {
    MINI_1X1("1×1 Tile", 1, 1),
    PILL_2X1("2×1 Pill", 2, 1),
    COMPACT_1X1("2×2 Square", 2, 2),
    WIDE_4X1("4×1 Strip", 4, 1),
    WIDE_2X1("4×2 Banner", 4, 2),
    FEATURED_2X2("4×3 Feature", 4, 3);

    fun resolvedCols(gridColumns: Int): Int {
        val maxCols = gridColumns.coerceIn(4, 5)
        return when (this) {
            MINI_1X1 -> 1
            PILL_2X1, COMPACT_1X1 -> 2.coerceAtMost(maxCols)
            WIDE_4X1, WIDE_2X1, FEATURED_2X2 -> maxCols
        }
    }
}

@Immutable
data class CustomPhotoWidget(
    val id: String = UUID.randomUUID().toString(),
    val widgetType: HomeWidgetType = HomeWidgetType.PHOTO,
    val imagePath: String? = null,
    val curatedArtwork: CuratedArtwork = CuratedArtwork.OPHELIA,
    val frameStyle: PhotoWidgetFrameStyle = PhotoWidgetFrameStyle.FROSTED_CARD,
    val surfaceStyle: WidgetSurfaceStyle = WidgetSurfaceStyle.CLEAR_GLASS,
    val sizeSpan: WidgetSizeSpan = WidgetSizeSpan.COMPACT_1X1,
    val caption: String = "",
    val customTitle: String = "",
    val customSubtitle: String = "",
    val accentHex: Long? = null,
    val pageIndex: Int = 0,
    val orderIndex: Int = 0,
    val clockVariant: ClockWidgetVariant = ClockWidgetVariant.STACKED_BOLD
)

@Immutable
data class HostedAppWidget(
    val appWidgetId: Int,
    val providerPackage: String = "",
    val label: String = "System Widget",
    val sizeSpan: WidgetSizeSpan = WidgetSizeSpan.WIDE_2X1,
    val pageIndex: Int = 0,
    val orderIndex: Int = 0
)

@Immutable
data class HomeFolder(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val packages: List<String> = emptyList(),
    val isLarge2x2: Boolean = false,
    val pageIndex: Int = 0,
    val orderIndex: Int = 0
)

enum class GlassTintEffect(val title: String) {
    ORION_BLUE("Orion Blue"),
    SAPPHIRE("Sapphire"),
    AMBER_GOLD("Warm Amber"),
    ROSE_QUARTZ("Rose Frost"),
    WALLPAPER_MATCH("Wallpaper Match"),
    NEUTRAL_FROST("Pure Crystal")
}

enum class CalendarWidgetStyle(val title: String) {
    LIQUID_GLASS("iOS 26 Glass"),
    VINTAGE_PARCHMENT("Parchment")
}

enum class HomeWidgetPreset(val title: String) {
    ORIGIN_ATOMIC("Orion 6 Atomic Bar"),
    RENAISSANCE_SUITE("Gallery + Calendar + Ring"),
    BAROQUE_EDITORIAL("Quote + Framed Art + Calendar"),
    FRESCO_EXPRESSIVE("Scalloped Art + Pill Frame"),
    MINIMAL_CLOCK("Clean / Custom Only")
}

enum class IconShapeStyle(val title: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    SCALLOPED("Flower"),
    PEBBLE("Pebble"),
    ROUNDED_SQUARE("Soft Square"),
    CUSTOM("Custom Radius")
}

enum class IconVisualStyle(val title: String) {
    RADIANT_GLASS("Orion Crystal"),
    CLEAR_GLASS("iOS 26 Clear"),
    DARK_ICONS("iOS 18 Dark"),
    TINTED_MONOCHROME("iOS 18 Tinted"),
    VINTAGE_GOLD("Gilded Frame"),
    ORIGINAL("Original")
}

enum class IconSizeOption(val title: String, val sizeDp: Int) {
    COMPACT("Small", 48),
    STANDARD("Standard", 56),
    LARGE("Large", 64)
}

enum class ClockStyle(val title: String) {
    RENAISSANCE_ITALIC("Renaissance"),
    EDITORIAL_SERIF("Editorial Serif"),
    BOLD_EXPRESSIVE("Expressive"),
    MODERN_GEOMETRIC("Geometric")
}

enum class ClockColorStyle(val title: String) {
    GRADIENT_ACCENT("Accent Glow"),
    PURE_WHITE("Pure White"),
    LIQUID_GLASS("Frosted Glass"),
    VINTAGE_GOLD("Warm Parchment"),
    CUSTOM_TINT("Custom Color")
}

enum class AccentTheme(val title: String) {
    SEPIA_BRONZE("Sepia"),
    CRIMSON_GOLD("Crimson"),
    OCHRE_AMBER("Ochre"),
    AURORA_CYAN("Aurora"),
    SAPPHIRE_BLUE("Sapphire"),
    SOLAR_CORAL("Coral"),
    EMERALD_MINT("Emerald"),
    ELECTRIC_VIOLET("Violet"),
    OBSIDIAN_MONO("Mono"),
    DYNAMIC_SYSTEM("Dynamic"),
    CUSTOM_SPECTRUM("Custom Hue")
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
    APP_DRAWER("App Library"),
    LOCK_SCREEN("Lock Screen"),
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

@Immutable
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

@Immutable
data class DeviceTelemetry(
    val batteryPercent: Int = 85,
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

@Immutable
data class LockScreenNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTimeMs: Long,
    val category: String? = null,
    val isOngoing: Boolean = false,
    val isClearable: Boolean = true,
    val groupCount: Int = 1
)

@Immutable
data class LiveSystemActivity(
    val isCallActive: Boolean = false,
    val callLabel: String = "",
    val callStartedAtMs: Long = 0L,
    val isMusicPlaying: Boolean = false,
    val hasActiveMediaSession: Boolean = false,
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicSourcePackage: String? = null,
    val musicDurationMs: Long = 0L,
    val musicPositionMs: Long = 0L,
    val hasNotificationAccess: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val notificationCounts: Map<String, Int> = emptyMap(),
    val notifications: List<LockScreenNotification> = emptyList()
)

@Immutable
data class LauncherConfig(
    val activeThemePack: AestheticThemePack = AestheticThemePack.ORIGIN_IOS_FUSION,
    val blendPreset: OsBlendPreset = OsBlendPreset.HYBRID_FUSION,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.AURORA_GLASS,
    val customWallpaperPath: String? = null,
    val liquidGlassEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val blurEnabled: Boolean = true,
    val blueGlassEffect: Boolean = true,
    val glassTintEffect: GlassTintEffect = GlassTintEffect.ORION_BLUE,
    val wallpaperBlurDp: Float = 0f,
    val wallpaperDimAlpha: Float = 0.04f,
    val wallpaperParallax: Boolean = true,
    val glassIntensity: Float = 0.78f,
    val glassCornerRadiusDp: Float = 26f,
    val specularBorders: Boolean = true,
    val gridColumns: Int = 4,
    val iconShape: IconShapeStyle = IconShapeStyle.SQUIRCLE,
    val iconCornerRadiusFraction: Float = 0.28f,
    val iconVisualStyle: IconVisualStyle = IconVisualStyle.RADIANT_GLASS,
    val iconSize: IconSizeOption = IconSizeOption.STANDARD,
    val iconCustomSizeDp: Float = 56f,
    val iconTintStrength: Float = 0.72f,
    val showAppLabels: Boolean = true,
    val showNotificationBadges: Boolean = true,
    val showHomeSearchBar: Boolean = false,
    val showDock: Boolean = true,
    val dockFloatingGlass: Boolean = true,
    val dockIconCount: Int = 4,
    val showDockLibraryTile: Boolean = true,
    val showHomeClock: Boolean = false,
    val showAtAGlancePill: Boolean = false,
    val homeClockSizeSp: Float = 64f,
    val clockStyle: ClockStyle = ClockStyle.BOLD_EXPRESSIVE,
    val clockColorStyle: ClockColorStyle = ClockColorStyle.GRADIENT_ACCENT,
    val use24HourClock: Boolean = false,
    val lockWallpaperPreset: LockWallpaperPreset = LockWallpaperPreset.CREATION_HANDS,
    val customLockWallpaperPath: String? = null,
    val lockClockScale: Float = 1.75f,
    val lockDepthEffect: Boolean = true,
    val lockShowTopWidget: Boolean = false,
    val lockShowBottomWidgets: Boolean = false,
    val lockNotificationStyle: LockNotificationStyle = LockNotificationStyle.STACK,
    val defaultLockScreenEnabled: Boolean = false,
    val lockPasscodeEnabled: Boolean = false,
    val lockPasscodeHash: String = "",
    val lockPasscodeSalt: String = "",
    val lockPasscodeLength: Int = 4,
    val lockFingerprintEnabled: Boolean = false,
    val assistiveTouchEnabled: Boolean = true,
    val alwaysOnOverlayEnabled: Boolean = false,
    val jiggleOnEdit: Boolean = true,
    val showHomeWidgets: Boolean = true,
    val homeWidgetPreset: HomeWidgetPreset = HomeWidgetPreset.MINIMAL_CLOCK,
    val photoWidgetFrameStyle: PhotoWidgetFrameStyle = PhotoWidgetFrameStyle.FROSTED_CARD,
    val calendarWidgetStyle: CalendarWidgetStyle = CalendarWidgetStyle.LIQUID_GLASS,
    val selectedArtwork: CuratedArtwork = CuratedArtwork.OPHELIA,
    val customWidgetPhotoPath: String? = null,
    val customWidgets: List<CustomPhotoWidget> = emptyList(),
    val hostedAppWidgets: List<HostedAppWidget> = emptyList(),
    val extraHomePages: Int = 0,
    val dailyQuote: String = "Happy Every Day — Live in your own confidence",
    val accentTheme: AccentTheme = AccentTheme.AURORA_CYAN,
    val customAccentColor: Long? = null,
    val autoMatchWallpaperColors: Boolean = true,
    val extractedPrimaryColor: Long? = null,
    val extractedSecondaryColor: Long? = null,
    val activeFocusMode: FocusMode = FocusMode.PERSONAL,
    val swipeDownAction: GestureAction = GestureAction.SPOTLIGHT_SEARCH,
    val doubleTapAction: GestureAction = GestureAction.LOCK_SCREEN,
    val hapticsEnabled: Boolean = true,
    val screenBrightness: Float = -1f,
    val autoGroupHomeFolders: Boolean = true,
    val homeFolders: List<HomeFolder> = emptyList(),
    val pinnedHomePackages: List<String> = emptyList(),
    val dockPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val customLabels: Map<String, String> = emptyMap(),
    val appLaunchCounts: Map<String, Int> = emptyMap(),
    val recentSearches: List<String> = emptyList(),
    val quickNote: String = "Tap to jot a quick focus note or reminder…"
)

enum class StudioTab(val title: String) {
    PRESETS("Aether Hub"),
    WIDGETS("Widgets"),
    GLASS_WALL("Wallpaper"),
    ICONS_GRID("Icons & Grid"),
    CLOCK_LOCK("Clock & Lock"),
    GESTURES_APPS("Gestures")
}

@Immutable
data class FocusTimerState(
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val mediaPlaying: Boolean = false,
    val trackTitle: String = "Ambient Glass",
    val trackArtist: String = "Spatial Focus Mix"
)

@Immutable
data class LauncherUiState(
    val config: LauncherConfig = LauncherConfig(),
    val allApps: List<AppEntry> = emptyList(),
    val appIcons: Map<String, ImageBitmap> = emptyMap(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val liveActivity: LiveSystemActivity = LiveSystemActivity(),
    val timerState: FocusTimerState = FocusTimerState(),
    val isLoadingApps: Boolean = true,
    val showLockScreen: Boolean = false,
    val showAppDrawer: Boolean = false,
    val showControlCenter: Boolean = false,
    val showSpotlight: Boolean = false,
    val showCustomizationStudio: Boolean = false,
    val showHomeCustomizeSheet: Boolean = false,
    val showAddWidgetDialog: Boolean = false,
    val showCreateFolderDialog: Boolean = false,
    val editingWidget: CustomPhotoWidget? = null,
    val pendingWidgetPageIndex: Int = 0,
    val transientBlankPageIndex: Int? = null,
    val requestedHomeSubPage: Int? = null,
    val expandedFolder: HomeFolder? = null,
    val studioTab: StudioTab = StudioTab.PRESETS,
    val searchQuery: String = "",
    val selectedDrawerCategory: AppCategory? = null,
    val contextMenuApp: AppEntry? = null,
    val renameTargetApp: AppEntry? = null,
    val isHomeEditMode: Boolean = false,
    val selectedEditItemKey: String? = null,
    val isDefaultLauncher: Boolean = false,
    val defaultLauncherPromptDismissed: Boolean = false,
    val statusBannerMessage: String? = null
)
