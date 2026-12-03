package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.model.AccentTheme
import com.example.model.AestheticThemePack
import com.example.model.CalendarWidgetStyle
import com.example.model.ClockColorStyle
import com.example.model.ClockStyle
import com.example.model.ClockWidgetVariant
import com.example.model.CuratedArtwork
import com.example.model.CustomPhotoWidget
import com.example.model.FocusMode
import com.example.model.GestureAction
import com.example.model.GlassTintEffect
import com.example.model.HomeFolder
import com.example.model.HomeWidgetPreset
import com.example.model.HomeWidgetType
import com.example.model.HostedAppWidget
import com.example.model.IconShapeStyle
import com.example.model.IconSizeOption
import com.example.model.IconVisualStyle
import com.example.model.LauncherConfig
import com.example.model.LockNotificationStyle
import com.example.model.LockWallpaperPreset
import com.example.model.OsBlendPreset
import com.example.model.PhotoWidgetFrameStyle
import com.example.model.WallpaperPreset
import com.example.model.WidgetSizeSpan
import com.example.model.WidgetSurfaceStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

private val launcherDataStores = ConcurrentHashMap<String, DataStore<Preferences>>()

private fun getLauncherDataStore(context: Context): DataStore<Preferences> {
    val appContext = context.applicationContext ?: context
    val file = appContext.preferencesDataStoreFile("aether_launcher_prefs")
    val key = runCatching { file.canonicalPath }.getOrElse { file.absolutePath }
    return launcherDataStores.getOrPut(key) {
        PreferenceDataStoreFactory.create(produceFile = { file })
    }
}

class LauncherPreferencesRepository(private val context: Context) {

    private val dataStore: DataStore<Preferences>
        get() = getLauncherDataStore(context)

    private object Keys {
        val THEME_PACK = stringPreferencesKey("theme_pack")
        val BLEND_PRESET = stringPreferencesKey("blend_preset")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val WALLPAPER_BLUR = floatPreferencesKey("wallpaper_blur")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        val WALLPAPER_PARALLAX = booleanPreferencesKey("wallpaper_parallax")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val GLASS_CORNER_RADIUS = floatPreferencesKey("glass_corner_radius")
        val SPECULAR_BORDERS = booleanPreferencesKey("specular_borders")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_CORNER_RADIUS_FRACTION = floatPreferencesKey("icon_corner_radius_fraction")
        val ICON_VISUAL_STYLE = stringPreferencesKey("icon_visual_style")
        val ICON_SIZE = stringPreferencesKey("icon_size")
        val ICON_CUSTOM_SIZE_DP = floatPreferencesKey("icon_custom_size_dp")
        val ICON_TINT_STRENGTH = floatPreferencesKey("icon_tint_strength")
        val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
        val SHOW_NOTIFICATION_BADGES = booleanPreferencesKey("show_notification_badges")
        val SHOW_HOME_SEARCH_BAR = booleanPreferencesKey("show_home_search_bar")
        val SHOW_DOCK = booleanPreferencesKey("show_dock")
        val DOCK_FLOATING_GLASS = booleanPreferencesKey("dock_floating_glass")
        val DOCK_ICON_COUNT = intPreferencesKey("dock_icon_count")
        val SHOW_DOCK_LIBRARY_TILE = booleanPreferencesKey("show_dock_library_tile")
        val SHOW_HOME_CLOCK = booleanPreferencesKey("show_home_clock")
        val SHOW_AT_A_GLANCE_PILL = booleanPreferencesKey("show_at_a_glance_pill")
        val HOME_CLOCK_SIZE_SP = floatPreferencesKey("home_clock_size_sp")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_COLOR_STYLE = stringPreferencesKey("clock_color_style")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val SHOW_HOME_WIDGETS = booleanPreferencesKey("show_home_widgets")
        val HOME_WIDGET_PRESET = stringPreferencesKey("home_widget_preset")
        val PHOTO_WIDGET_FRAME = stringPreferencesKey("photo_widget_frame")
        val CALENDAR_WIDGET_STYLE = stringPreferencesKey("calendar_widget_style")
        val SELECTED_ARTWORK = stringPreferencesKey("selected_artwork")
        val CUSTOM_WIDGET_PHOTO_PATH = stringPreferencesKey("custom_widget_photo_path")
        val CUSTOM_WIDGETS_LIST = stringPreferencesKey("custom_widgets_list")
        val HOSTED_APP_WIDGETS_LIST = stringPreferencesKey("hosted_app_widgets_list")
        val DAILY_QUOTE = stringPreferencesKey("daily_quote")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val CUSTOM_ACCENT_COLOR = longPreferencesKey("custom_accent_color")
        val ACTIVE_FOCUS_MODE = stringPreferencesKey("active_focus_mode")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val JIGGLE_ON_EDIT = booleanPreferencesKey("jiggle_on_edit")
        val SCREEN_BRIGHTNESS = floatPreferencesKey("screen_brightness")
        val PINNED_HOME = stringPreferencesKey("pinned_home_ordered")
        val DOCK_PACKAGES = stringPreferencesKey("dock_packages_ordered")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val CUSTOM_LABELS = stringPreferencesKey("custom_labels_encoded")
        val APP_LAUNCH_COUNTS = stringPreferencesKey("app_launch_counts")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val QUICK_NOTE = stringPreferencesKey("quick_note")
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
        val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val BLUR_ENABLED = booleanPreferencesKey("blur_enabled")
        val BLUE_GLASS_EFFECT = booleanPreferencesKey("blue_glass_effect")
        val GLASS_TINT_EFFECT = stringPreferencesKey("glass_tint_effect")
        val AUTO_GROUP_HOME_FOLDERS = booleanPreferencesKey("auto_group_home_folders")
        val HOME_FOLDERS = stringPreferencesKey("home_folders")
        val AUTO_MATCH_WALLPAPER_COLORS = booleanPreferencesKey("auto_match_wallpaper_colors")
        val EXTRACTED_PRIMARY_COLOR = longPreferencesKey("extracted_primary_color")
        val EXTRACTED_SECONDARY_COLOR = longPreferencesKey("extracted_secondary_color")
        val EXTRA_HOME_PAGES = intPreferencesKey("extra_home_pages")
        val ASSISTIVE_TOUCH_ENABLED = booleanPreferencesKey("assistive_touch_enabled")
        val ALWAYS_ON_OVERLAY_ENABLED = booleanPreferencesKey("always_on_overlay_enabled")
        val LOCK_WALLPAPER_PRESET = stringPreferencesKey("lock_wallpaper_preset")
        val CUSTOM_LOCK_WALLPAPER_PATH = stringPreferencesKey("custom_lock_wallpaper_path")
        val LOCK_CLOCK_SCALE = floatPreferencesKey("lock_clock_scale")
        val LOCK_DEPTH_EFFECT = booleanPreferencesKey("lock_depth_effect")
        val LOCK_SHOW_TOP_WIDGET = booleanPreferencesKey("lock_show_top_widget")
        val LOCK_SHOW_BOTTOM_WIDGETS = booleanPreferencesKey("lock_show_bottom_widgets")
        val LOCK_NOTIFICATION_STYLE = stringPreferencesKey("lock_notification_style")
        val DEFAULT_LOCK_SCREEN_ENABLED = booleanPreferencesKey("default_lock_screen_enabled")
        val LOCK_PASSCODE_ENABLED = booleanPreferencesKey("lock_passcode_enabled")
        val LOCK_PASSCODE_HASH = stringPreferencesKey("lock_passcode_hash")
        val LOCK_PASSCODE_SALT = stringPreferencesKey("lock_passcode_salt")
        val LOCK_PASSCODE_LENGTH = intPreferencesKey("lock_passcode_length")
        val LOCK_FINGERPRINT_ENABLED = booleanPreferencesKey("lock_fingerprint_enabled")
        val SYSTEM_LOCK_SYNCED_V4 = booleanPreferencesKey("system_lock_synced_v4")
    }

    val configFlow: Flow<LauncherConfig> = dataStore.data.map { prefs ->
        decodeConfig(prefs)
    }

    suspend fun migrateToOrionFusionIfNeeded() {
        dataStore.edit { prefs ->
            val version = prefs[Keys.SCHEMA_VERSION] ?: 1
            if (version < 2) {
                prefs[Keys.THEME_PACK] = AestheticThemePack.ORIGIN_IOS_FUSION.name
                prefs[Keys.BLEND_PRESET] = OsBlendPreset.HYBRID_FUSION.name
                prefs[Keys.WALLPAPER_PRESET] = WallpaperPreset.AURORA_GLASS.name
                prefs[Keys.WALLPAPER_BLUR] = 0f
                prefs[Keys.WALLPAPER_DIM] = 0.04f
                prefs[Keys.GLASS_INTENSITY] = 0.78f
                prefs[Keys.SPECULAR_BORDERS] = true
                prefs[Keys.ICON_SHAPE] = IconShapeStyle.SQUIRCLE.name
                prefs[Keys.ICON_VISUAL_STYLE] = IconVisualStyle.RADIANT_GLASS.name
                prefs[Keys.CLOCK_STYLE] = ClockStyle.BOLD_EXPRESSIVE.name
                prefs[Keys.ACCENT_THEME] = AccentTheme.AURORA_CYAN.name
            }
            if (version < 3) {
                // Switch to movable Clock widget inside the 2D Home grid + essential-only folders
                prefs[Keys.SHOW_HOME_CLOCK] = false
                prefs[Keys.SHOW_AT_A_GLANCE_PILL] = false
                prefs[Keys.HOME_WIDGET_PRESET] = HomeWidgetPreset.MINIMAL_CLOCK.name
                prefs[Keys.SHOW_NOTIFICATION_BADGES] = true

                val existingWidgets = decodeCustomWidgets(prefs[Keys.CUSTOM_WIDGETS_LIST])
                if (existingWidgets.none { it.widgetType == HomeWidgetType.CLOCK }) {
                    val defaultClock = CustomPhotoWidget(
                        id = "default_movable_clock",
                        widgetType = HomeWidgetType.CLOCK,
                        surfaceStyle = WidgetSurfaceStyle.DARK_FROST,
                        sizeSpan = WidgetSizeSpan.COMPACT_1X1,
                        pageIndex = 0,
                        orderIndex = 2,
                        clockVariant = ClockWidgetVariant.STACKED_BOLD
                    )
                    prefs[Keys.CUSTOM_WIDGETS_LIST] = encodeCustomWidgets(listOf(defaultClock) + existingWidgets)
                }

                val oldAutoIds = setOf(
                    "folder_google",
                    "folder_comms",
                    "folder_media",
                    "folder_creativity",
                    "folder_productivity",
                    "folder_utilities"
                )
                val existingFolders = decodeHomeFolders(prefs[Keys.HOME_FOLDERS])
                if (existingFolders.isNotEmpty() && existingFolders.all { it.id in oldAutoIds }) {
                    prefs[Keys.HOME_FOLDERS] = ""
                }
            }
            if (version < 4) {
                prefs[Keys.LOCK_WALLPAPER_PRESET] = LockWallpaperPreset.ANGEL_ASCENSION.name
                prefs[Keys.LOCK_DEPTH_EFFECT] = true
                prefs[Keys.LOCK_NOTIFICATION_STYLE] = LockNotificationStyle.STACK.name
            }
            if (version < 5) {
                prefs[Keys.LOCK_CLOCK_SCALE] = 1.65f
                prefs[Keys.LOCK_SHOW_TOP_WIDGET] = false
                prefs[Keys.LOCK_SHOW_BOTTOM_WIDGETS] = false
            }
            if (version < 6) {
                prefs[Keys.LOCK_WALLPAPER_PRESET] = LockWallpaperPreset.CREATION_HANDS.name
                prefs[Keys.LOCK_CLOCK_SCALE] = 1.75f
                prefs[Keys.LOCK_DEPTH_EFFECT] = true
                prefs[Keys.LOCK_SHOW_TOP_WIDGET] = false
                prefs[Keys.LOCK_SHOW_BOTTOM_WIDGETS] = false
                prefs[Keys.SYSTEM_LOCK_SYNCED_V4] = false
            }
            if (version < 7) {
                prefs[Keys.DEFAULT_LOCK_SCREEN_ENABLED] = true
                prefs[Keys.SCHEMA_VERSION] = 7
            }
        }
    }

    suspend fun shouldRunInitialSystemLockSync(): Boolean {
        val prefs = dataStore.data.first()
        return prefs[Keys.SYSTEM_LOCK_SYNCED_V4] != true
    }

    suspend fun markInitialSystemLockSyncDone() {
        dataStore.edit { prefs ->
            prefs[Keys.SYSTEM_LOCK_SYNCED_V4] = true
        }
    }

    private fun decodeConfig(prefs: Preferences): LauncherConfig {
        val iconSizeOpt = prefs[Keys.ICON_SIZE].toEnum(IconSizeOption.STANDARD)
        return LauncherConfig(
            activeThemePack = prefs[Keys.THEME_PACK].toEnum(AestheticThemePack.ORIGIN_IOS_FUSION),
            blendPreset = prefs[Keys.BLEND_PRESET].toEnum(OsBlendPreset.HYBRID_FUSION),
            wallpaperPreset = prefs[Keys.WALLPAPER_PRESET].toEnum(WallpaperPreset.AURORA_GLASS),
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            liquidGlassEnabled = prefs[Keys.LIQUID_GLASS_ENABLED] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            blurEnabled = prefs[Keys.BLUR_ENABLED] ?: true,
            blueGlassEffect = prefs[Keys.BLUE_GLASS_EFFECT] ?: true,
            glassTintEffect = prefs[Keys.GLASS_TINT_EFFECT].toEnum(GlassTintEffect.ORION_BLUE),
            wallpaperBlurDp = prefs[Keys.WALLPAPER_BLUR] ?: 0f,
            wallpaperDimAlpha = prefs[Keys.WALLPAPER_DIM] ?: 0.04f,
            wallpaperParallax = prefs[Keys.WALLPAPER_PARALLAX] ?: true,
            glassIntensity = prefs[Keys.GLASS_INTENSITY] ?: 0.78f,
            glassCornerRadiusDp = (prefs[Keys.GLASS_CORNER_RADIUS] ?: 26f).coerceIn(12f, 36f),
            specularBorders = prefs[Keys.SPECULAR_BORDERS] ?: true,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
            iconShape = prefs[Keys.ICON_SHAPE].toEnum(IconShapeStyle.SQUIRCLE),
            iconCornerRadiusFraction = (prefs[Keys.ICON_CORNER_RADIUS_FRACTION] ?: 0.28f).coerceIn(0.08f, 0.50f),
            iconVisualStyle = prefs[Keys.ICON_VISUAL_STYLE].toEnum(IconVisualStyle.RADIANT_GLASS),
            iconSize = iconSizeOpt,
            iconCustomSizeDp = (prefs[Keys.ICON_CUSTOM_SIZE_DP] ?: iconSizeOpt.sizeDp.toFloat()).coerceIn(44f, 72f),
            iconTintStrength = (prefs[Keys.ICON_TINT_STRENGTH] ?: 0.72f).coerceIn(0.15f, 1f),
            showAppLabels = prefs[Keys.SHOW_APP_LABELS] ?: true,
            showNotificationBadges = prefs[Keys.SHOW_NOTIFICATION_BADGES] ?: true,
            showHomeSearchBar = prefs[Keys.SHOW_HOME_SEARCH_BAR] ?: false,
            showDock = prefs[Keys.SHOW_DOCK] ?: true,
            dockFloatingGlass = prefs[Keys.DOCK_FLOATING_GLASS] ?: true,
            dockIconCount = (prefs[Keys.DOCK_ICON_COUNT] ?: 4).coerceIn(3, 5),
            showDockLibraryTile = prefs[Keys.SHOW_DOCK_LIBRARY_TILE] ?: true,
            showHomeClock = prefs[Keys.SHOW_HOME_CLOCK] ?: false,
            showAtAGlancePill = prefs[Keys.SHOW_AT_A_GLANCE_PILL] ?: false,
            homeClockSizeSp = (prefs[Keys.HOME_CLOCK_SIZE_SP] ?: 64f).coerceIn(36f, 86f),
            clockStyle = prefs[Keys.CLOCK_STYLE].toEnum(ClockStyle.BOLD_EXPRESSIVE),
            clockColorStyle = prefs[Keys.CLOCK_COLOR_STYLE].toEnum(ClockColorStyle.GRADIENT_ACCENT),
            use24HourClock = prefs[Keys.USE_24_HOUR] ?: false,
            lockWallpaperPreset = prefs[Keys.LOCK_WALLPAPER_PRESET].toEnum(LockWallpaperPreset.CREATION_HANDS),
            customLockWallpaperPath = prefs[Keys.CUSTOM_LOCK_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            lockClockScale = (prefs[Keys.LOCK_CLOCK_SCALE] ?: 1.75f).coerceIn(1.00f, 2.10f),
            lockDepthEffect = prefs[Keys.LOCK_DEPTH_EFFECT] ?: true,
            lockShowTopWidget = prefs[Keys.LOCK_SHOW_TOP_WIDGET] ?: false,
            lockShowBottomWidgets = prefs[Keys.LOCK_SHOW_BOTTOM_WIDGETS] ?: false,
            lockNotificationStyle = prefs[Keys.LOCK_NOTIFICATION_STYLE].toEnum(LockNotificationStyle.STACK),
            defaultLockScreenEnabled = prefs[Keys.DEFAULT_LOCK_SCREEN_ENABLED] ?: true,
            lockPasscodeEnabled = prefs[Keys.LOCK_PASSCODE_ENABLED] ?: false,
            lockPasscodeHash = prefs[Keys.LOCK_PASSCODE_HASH] ?: "",
            lockPasscodeSalt = prefs[Keys.LOCK_PASSCODE_SALT] ?: "",
            lockPasscodeLength = if ((prefs[Keys.LOCK_PASSCODE_LENGTH] ?: 4) == 6) 6 else 4,
            lockFingerprintEnabled = prefs[Keys.LOCK_FINGERPRINT_ENABLED] ?: false,
            assistiveTouchEnabled = prefs[Keys.ASSISTIVE_TOUCH_ENABLED] ?: true,
            alwaysOnOverlayEnabled = prefs[Keys.ALWAYS_ON_OVERLAY_ENABLED] ?: false,
            jiggleOnEdit = prefs[Keys.JIGGLE_ON_EDIT] ?: true,
            showHomeWidgets = prefs[Keys.SHOW_HOME_WIDGETS] ?: true,
            homeWidgetPreset = prefs[Keys.HOME_WIDGET_PRESET].toEnum(HomeWidgetPreset.MINIMAL_CLOCK),
            photoWidgetFrameStyle = prefs[Keys.PHOTO_WIDGET_FRAME].toEnum(PhotoWidgetFrameStyle.FROSTED_CARD),
            calendarWidgetStyle = prefs[Keys.CALENDAR_WIDGET_STYLE].toEnum(CalendarWidgetStyle.LIQUID_GLASS),
            selectedArtwork = prefs[Keys.SELECTED_ARTWORK].toEnum(CuratedArtwork.OPHELIA),
            customWidgetPhotoPath = prefs[Keys.CUSTOM_WIDGET_PHOTO_PATH]?.takeIf { it.isNotBlank() },
            customWidgets = decodeCustomWidgets(prefs[Keys.CUSTOM_WIDGETS_LIST]),
            hostedAppWidgets = decodeHostedAppWidgets(prefs[Keys.HOSTED_APP_WIDGETS_LIST]),
            extraHomePages = (prefs[Keys.EXTRA_HOME_PAGES] ?: 0).coerceIn(0, 8),
            dailyQuote = prefs[Keys.DAILY_QUOTE] ?: "Happy Every Day — Live in your own confidence",
            accentTheme = prefs[Keys.ACCENT_THEME].toEnum(AccentTheme.AURORA_CYAN),
            customAccentColor = prefs[Keys.CUSTOM_ACCENT_COLOR],
            autoMatchWallpaperColors = prefs[Keys.AUTO_MATCH_WALLPAPER_COLORS] ?: true,
            extractedPrimaryColor = prefs[Keys.EXTRACTED_PRIMARY_COLOR],
            extractedSecondaryColor = prefs[Keys.EXTRACTED_SECONDARY_COLOR],
            activeFocusMode = prefs[Keys.ACTIVE_FOCUS_MODE].toEnum(FocusMode.PERSONAL),
            swipeDownAction = prefs[Keys.SWIPE_DOWN_ACTION].toEnum(GestureAction.SPOTLIGHT_SEARCH),
            doubleTapAction = prefs[Keys.DOUBLE_TAP_ACTION].toEnum(GestureAction.LOCK_SCREEN),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            screenBrightness = prefs[Keys.SCREEN_BRIGHTNESS] ?: -1f,
            autoGroupHomeFolders = prefs[Keys.AUTO_GROUP_HOME_FOLDERS] ?: true,
            homeFolders = decodeHomeFolders(prefs[Keys.HOME_FOLDERS]),
            pinnedHomePackages = decodeOrderedList(prefs[Keys.PINNED_HOME]),
            dockPackages = decodeOrderedList(prefs[Keys.DOCK_PACKAGES]),
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            customLabels = decodeMap(prefs[Keys.CUSTOM_LABELS]),
            appLaunchCounts = decodeIntMap(prefs[Keys.APP_LAUNCH_COUNTS]),
            recentSearches = decodeOrderedList(prefs[Keys.RECENT_SEARCHES]),
            quickNote = prefs[Keys.QUICK_NOTE] ?: "Tap to jot a quick focus note or reminder…"
        )
    }

    suspend fun updateConfig(transform: (LauncherConfig) -> LauncherConfig) {
        dataStore.edit { prefs ->
            val current = decodeConfig(prefs)
            val updated = transform(current)
            prefs[Keys.THEME_PACK] = updated.activeThemePack.name
            prefs[Keys.BLEND_PRESET] = updated.blendPreset.name
            prefs[Keys.WALLPAPER_PRESET] = updated.wallpaperPreset.name
            prefs[Keys.CUSTOM_WALLPAPER_PATH] = updated.customWallpaperPath ?: ""
            prefs[Keys.LIQUID_GLASS_ENABLED] = updated.liquidGlassEnabled
            prefs[Keys.ANIMATIONS_ENABLED] = updated.animationsEnabled
            prefs[Keys.BLUR_ENABLED] = updated.blurEnabled
            prefs[Keys.BLUE_GLASS_EFFECT] = updated.blueGlassEffect
            prefs[Keys.GLASS_TINT_EFFECT] = updated.glassTintEffect.name
            prefs[Keys.WALLPAPER_BLUR] = updated.wallpaperBlurDp
            prefs[Keys.WALLPAPER_DIM] = updated.wallpaperDimAlpha
            prefs[Keys.WALLPAPER_PARALLAX] = updated.wallpaperParallax
            prefs[Keys.GLASS_INTENSITY] = updated.glassIntensity
            prefs[Keys.GLASS_CORNER_RADIUS] = updated.glassCornerRadiusDp.coerceIn(12f, 36f)
            prefs[Keys.SPECULAR_BORDERS] = updated.specularBorders
            prefs[Keys.GRID_COLUMNS] = updated.gridColumns
            prefs[Keys.ICON_SHAPE] = updated.iconShape.name
            prefs[Keys.ICON_CORNER_RADIUS_FRACTION] = updated.iconCornerRadiusFraction.coerceIn(0.08f, 0.50f)
            prefs[Keys.ICON_VISUAL_STYLE] = updated.iconVisualStyle.name
            prefs[Keys.ICON_SIZE] = updated.iconSize.name
            prefs[Keys.ICON_CUSTOM_SIZE_DP] = updated.iconCustomSizeDp.coerceIn(44f, 72f)
            prefs[Keys.ICON_TINT_STRENGTH] = updated.iconTintStrength.coerceIn(0.15f, 1f)
            prefs[Keys.SHOW_APP_LABELS] = updated.showAppLabels
            prefs[Keys.SHOW_NOTIFICATION_BADGES] = updated.showNotificationBadges
            prefs[Keys.SHOW_HOME_SEARCH_BAR] = updated.showHomeSearchBar
            prefs[Keys.SHOW_DOCK] = updated.showDock
            prefs[Keys.DOCK_FLOATING_GLASS] = updated.dockFloatingGlass
            prefs[Keys.DOCK_ICON_COUNT] = updated.dockIconCount.coerceIn(3, 5)
            prefs[Keys.SHOW_DOCK_LIBRARY_TILE] = updated.showDockLibraryTile
            prefs[Keys.SHOW_HOME_CLOCK] = updated.showHomeClock
            prefs[Keys.SHOW_AT_A_GLANCE_PILL] = updated.showAtAGlancePill
            prefs[Keys.HOME_CLOCK_SIZE_SP] = updated.homeClockSizeSp.coerceIn(36f, 86f)
            prefs[Keys.CLOCK_STYLE] = updated.clockStyle.name
            prefs[Keys.CLOCK_COLOR_STYLE] = updated.clockColorStyle.name
            prefs[Keys.USE_24_HOUR] = updated.use24HourClock
            prefs[Keys.LOCK_WALLPAPER_PRESET] = updated.lockWallpaperPreset.name
            prefs[Keys.CUSTOM_LOCK_WALLPAPER_PATH] = updated.customLockWallpaperPath ?: ""
            prefs[Keys.LOCK_CLOCK_SCALE] = updated.lockClockScale.coerceIn(1.00f, 2.10f)
            prefs[Keys.LOCK_DEPTH_EFFECT] = updated.lockDepthEffect
            prefs[Keys.LOCK_SHOW_TOP_WIDGET] = updated.lockShowTopWidget
            prefs[Keys.LOCK_SHOW_BOTTOM_WIDGETS] = updated.lockShowBottomWidgets
            prefs[Keys.LOCK_NOTIFICATION_STYLE] = updated.lockNotificationStyle.name
            prefs[Keys.DEFAULT_LOCK_SCREEN_ENABLED] = updated.defaultLockScreenEnabled
            prefs[Keys.LOCK_PASSCODE_ENABLED] = updated.lockPasscodeEnabled
            prefs[Keys.LOCK_PASSCODE_HASH] = updated.lockPasscodeHash
            prefs[Keys.LOCK_PASSCODE_SALT] = updated.lockPasscodeSalt
            prefs[Keys.LOCK_PASSCODE_LENGTH] = if (updated.lockPasscodeLength == 6) 6 else 4
            prefs[Keys.LOCK_FINGERPRINT_ENABLED] = updated.lockFingerprintEnabled
            prefs[Keys.ASSISTIVE_TOUCH_ENABLED] = updated.assistiveTouchEnabled
            prefs[Keys.ALWAYS_ON_OVERLAY_ENABLED] = updated.alwaysOnOverlayEnabled
            prefs[Keys.JIGGLE_ON_EDIT] = updated.jiggleOnEdit
            prefs[Keys.SHOW_HOME_WIDGETS] = updated.showHomeWidgets
            prefs[Keys.HOME_WIDGET_PRESET] = updated.homeWidgetPreset.name
            prefs[Keys.PHOTO_WIDGET_FRAME] = updated.photoWidgetFrameStyle.name
            prefs[Keys.CALENDAR_WIDGET_STYLE] = updated.calendarWidgetStyle.name
            prefs[Keys.SELECTED_ARTWORK] = updated.selectedArtwork.name
            prefs[Keys.CUSTOM_WIDGET_PHOTO_PATH] = updated.customWidgetPhotoPath ?: ""
            prefs[Keys.CUSTOM_WIDGETS_LIST] = encodeCustomWidgets(updated.customWidgets)
            prefs[Keys.HOSTED_APP_WIDGETS_LIST] = encodeHostedAppWidgets(updated.hostedAppWidgets)
            prefs[Keys.EXTRA_HOME_PAGES] = updated.extraHomePages.coerceIn(0, 8)
            prefs[Keys.DAILY_QUOTE] = updated.dailyQuote
            prefs[Keys.ACCENT_THEME] = updated.accentTheme.name
            if (updated.customAccentColor != null) {
                prefs[Keys.CUSTOM_ACCENT_COLOR] = updated.customAccentColor
            } else {
                prefs.remove(Keys.CUSTOM_ACCENT_COLOR)
            }
            prefs[Keys.AUTO_MATCH_WALLPAPER_COLORS] = updated.autoMatchWallpaperColors
            if (updated.extractedPrimaryColor != null) {
                prefs[Keys.EXTRACTED_PRIMARY_COLOR] = updated.extractedPrimaryColor
            } else {
                prefs.remove(Keys.EXTRACTED_PRIMARY_COLOR)
            }
            if (updated.extractedSecondaryColor != null) {
                prefs[Keys.EXTRACTED_SECONDARY_COLOR] = updated.extractedSecondaryColor
            } else {
                prefs.remove(Keys.EXTRACTED_SECONDARY_COLOR)
            }
            prefs[Keys.ACTIVE_FOCUS_MODE] = updated.activeFocusMode.name
            prefs[Keys.SWIPE_DOWN_ACTION] = updated.swipeDownAction.name
            prefs[Keys.DOUBLE_TAP_ACTION] = updated.doubleTapAction.name
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.SCREEN_BRIGHTNESS] = updated.screenBrightness
            prefs[Keys.AUTO_GROUP_HOME_FOLDERS] = updated.autoGroupHomeFolders
            prefs[Keys.HOME_FOLDERS] = encodeHomeFolders(updated.homeFolders)
            prefs[Keys.PINNED_HOME] = encodeOrderedList(updated.pinnedHomePackages)
            prefs[Keys.DOCK_PACKAGES] = encodeOrderedList(updated.dockPackages)
            prefs[Keys.HIDDEN_PACKAGES] = updated.hiddenPackages
            prefs[Keys.CUSTOM_LABELS] = encodeMap(updated.customLabels)
            prefs[Keys.APP_LAUNCH_COUNTS] = encodeIntMap(updated.appLaunchCounts)
            prefs[Keys.RECENT_SEARCHES] = encodeOrderedList(updated.recentSearches)
            prefs[Keys.QUICK_NOTE] = updated.quickNote
            prefs[Keys.SCHEMA_VERSION] = 7
        }
    }

    private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T {
        if (this == null) return default
        return runCatching { enumValueOf<T>(this) }.getOrDefault(default)
    }

    private fun encodeOrderedList(items: List<String>): String =
        items.filter { it.isNotBlank() }.joinToString("|") { URLEncoder.encode(it, "UTF-8") }

    private fun decodeOrderedList(raw: String?): List<String> =
        raw?.split("|")?.filter { it.isNotBlank() }?.mapNotNull {
            runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull()
        } ?: emptyList()

    private fun encodeMap(map: Map<String, String>): String =
        map.entries.joinToString(";") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }

    private fun decodeMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split("=", limit = 2)
            if (parts.size == 2) {
                runCatching {
                    URLDecoder.decode(parts[0], "UTF-8") to URLDecoder.decode(parts[1], "UTF-8")
                }.getOrNull()
            } else null
        }.toMap()
    }

    private fun encodeIntMap(map: Map<String, Int>): String =
        encodeMap(map.mapValues { it.value.toString() })

    private fun decodeIntMap(raw: String?): Map<String, Int> =
        decodeMap(raw).mapNotNull { (k, v) -> v.toIntOrNull()?.let { k to it } }.toMap()

    private fun encodeCustomWidgets(list: List<CustomPhotoWidget>): String =
        list.joinToString("\n") { w ->
            listOf(
                URLEncoder.encode(w.id, "UTF-8"),
                URLEncoder.encode(w.imagePath ?: "", "UTF-8"),
                w.curatedArtwork.name,
                w.frameStyle.name,
                w.sizeSpan.name,
                URLEncoder.encode(w.caption, "UTF-8"),
                w.pageIndex.toString(),
                w.widgetType.name,
                w.surfaceStyle.name,
                URLEncoder.encode(w.customTitle, "UTF-8"),
                URLEncoder.encode(w.customSubtitle, "UTF-8"),
                w.accentHex?.toString() ?: "",
                w.orderIndex.toString(),
                w.clockVariant.name
            ).joinToString("|")
        }

    private fun decodeCustomWidgets(raw: String?): List<CustomPhotoWidget> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 6) return@mapNotNull null
            runCatching {
                val frame = parts[3].toEnum(PhotoWidgetFrameStyle.FROSTED_CARD)
                val fallbackSurface = when (frame) {
                    PhotoWidgetFrameStyle.FROSTED_CARD -> WidgetSurfaceStyle.CLEAR_GLASS
                    PhotoWidgetFrameStyle.GILDED_GOLD -> WidgetSurfaceStyle.GILDED_GOLD
                    PhotoWidgetFrameStyle.SCALLOPED_FLOWER -> WidgetSurfaceStyle.SCALLOPED_FLOWER
                    PhotoWidgetFrameStyle.CAPSULE_PILL -> WidgetSurfaceStyle.CAPSULE_PILL
                }
                CustomPhotoWidget(
                    id = URLDecoder.decode(parts[0], "UTF-8"),
                    imagePath = URLDecoder.decode(parts[1], "UTF-8").takeIf { it.isNotBlank() },
                    curatedArtwork = parts[2].toEnum(CuratedArtwork.OPHELIA),
                    frameStyle = frame,
                    sizeSpan = parts[4].toEnum(WidgetSizeSpan.COMPACT_1X1),
                    caption = URLDecoder.decode(parts[5], "UTF-8"),
                    pageIndex = parts.getOrNull(6)?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                    widgetType = parts.getOrNull(7).toEnum(HomeWidgetType.PHOTO),
                    surfaceStyle = parts.getOrNull(8).toEnum(fallbackSurface),
                    customTitle = parts.getOrNull(9)?.let { URLDecoder.decode(it, "UTF-8") }.orEmpty(),
                    customSubtitle = parts.getOrNull(10)?.let { URLDecoder.decode(it, "UTF-8") }.orEmpty(),
                    accentHex = parts.getOrNull(11)?.toLongOrNull(),
                    orderIndex = parts.getOrNull(12)?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                    clockVariant = parts.getOrNull(13).toEnum(ClockWidgetVariant.STACKED_BOLD)
                )
            }.getOrNull()
        }
    }

    private fun encodeHostedAppWidgets(list: List<HostedAppWidget>): String =
        list.joinToString("\n") { w ->
            listOf(
                w.appWidgetId.toString(),
                URLEncoder.encode(w.providerPackage, "UTF-8"),
                URLEncoder.encode(w.label, "UTF-8"),
                w.sizeSpan.name,
                w.pageIndex.toString(),
                w.orderIndex.toString()
            ).joinToString("|")
        }

    private fun decodeHostedAppWidgets(raw: String?): List<HostedAppWidget> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 5) return@mapNotNull null
            runCatching {
                val id = parts[0].toIntOrNull() ?: return@mapNotNull null
                HostedAppWidget(
                    appWidgetId = id,
                    providerPackage = URLDecoder.decode(parts[1], "UTF-8"),
                    label = URLDecoder.decode(parts[2], "UTF-8"),
                    sizeSpan = parts[3].toEnum(WidgetSizeSpan.WIDE_2X1),
                    pageIndex = parts[4].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                    orderIndex = parts.getOrNull(5)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                )
            }.getOrNull()
        }
    }

    private fun encodeHomeFolders(folders: List<HomeFolder>): String =
        folders.joinToString("\n") { f ->
            val pkgs = f.packages.joinToString(",") { URLEncoder.encode(it, "UTF-8") }
            listOf(
                URLEncoder.encode(f.id, "UTF-8"),
                URLEncoder.encode(f.name, "UTF-8"),
                pkgs,
                f.isLarge2x2.toString(),
                f.pageIndex.toString(),
                f.orderIndex.toString()
            ).joinToString("|")
        }

    private fun decodeHomeFolders(raw: String?): List<HomeFolder> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 3) return@mapNotNull null
            runCatching {
                val pkgs = parts[2].split(",").filter { it.isNotBlank() }.mapNotNull {
                    runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull()
                }
                HomeFolder(
                    id = URLDecoder.decode(parts[0], "UTF-8"),
                    name = URLDecoder.decode(parts[1], "UTF-8"),
                    packages = pkgs,
                    isLarge2x2 = parts.getOrNull(3)?.toBooleanStrictOrNull() ?: false,
                    pageIndex = parts.getOrNull(4)?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                    orderIndex = parts.getOrNull(5)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                )
            }.getOrNull()
        }
    }
}
