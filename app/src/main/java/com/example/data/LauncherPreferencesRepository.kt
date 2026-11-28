package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentTheme
import com.example.model.ClockStyle
import com.example.model.FocusMode
import com.example.model.GestureAction
import com.example.model.IconShapeStyle
import com.example.model.IconSizeOption
import com.example.model.IconVisualStyle
import com.example.model.LauncherConfig
import com.example.model.OsBlendPreset
import com.example.model.WallpaperPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.net.URLDecoder
import java.net.URLEncoder

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "aether_launcher_prefs")

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val BLEND_PRESET = stringPreferencesKey("blend_preset")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val WALLPAPER_BLUR = floatPreferencesKey("wallpaper_blur")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        val WALLPAPER_PARALLAX = booleanPreferencesKey("wallpaper_parallax")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val SPECULAR_BORDERS = booleanPreferencesKey("specular_borders")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_VISUAL_STYLE = stringPreferencesKey("icon_visual_style")
        val ICON_SIZE = stringPreferencesKey("icon_size")
        val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
        val SHOW_DOCK = booleanPreferencesKey("show_dock")
        val DOCK_FLOATING_GLASS = booleanPreferencesKey("dock_floating_glass")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val SHOW_DYNAMIC_ISLAND = booleanPreferencesKey("show_dynamic_island")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val ACTIVE_FOCUS_MODE = stringPreferencesKey("active_focus_mode")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SCREEN_BRIGHTNESS = floatPreferencesKey("screen_brightness")
        val PINNED_HOME = stringPreferencesKey("pinned_home_ordered")
        val DOCK_PACKAGES = stringPreferencesKey("dock_packages_ordered")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val CUSTOM_LABELS = stringPreferencesKey("custom_labels_encoded")
        val QUICK_NOTE = stringPreferencesKey("quick_note")
    }

    val configFlow: Flow<LauncherConfig> = context.launcherDataStore.data.map { prefs ->
        LauncherConfig(
            blendPreset = prefs[Keys.BLEND_PRESET].toEnum(OsBlendPreset.HYBRID_FUSION),
            wallpaperPreset = prefs[Keys.WALLPAPER_PRESET].toEnum(WallpaperPreset.AURORA_GLASS),
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            wallpaperBlurDp = prefs[Keys.WALLPAPER_BLUR] ?: 0f,
            wallpaperDimAlpha = prefs[Keys.WALLPAPER_DIM] ?: 0.16f,
            wallpaperParallax = prefs[Keys.WALLPAPER_PARALLAX] ?: true,
            glassIntensity = prefs[Keys.GLASS_INTENSITY] ?: 0.65f,
            specularBorders = prefs[Keys.SPECULAR_BORDERS] ?: true,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
            iconShape = prefs[Keys.ICON_SHAPE].toEnum(IconShapeStyle.SQUIRCLE),
            iconVisualStyle = prefs[Keys.ICON_VISUAL_STYLE].toEnum(IconVisualStyle.ORIGINAL),
            iconSize = prefs[Keys.ICON_SIZE].toEnum(IconSizeOption.STANDARD),
            showAppLabels = prefs[Keys.SHOW_APP_LABELS] ?: true,
            showDock = prefs[Keys.SHOW_DOCK] ?: true,
            dockFloatingGlass = prefs[Keys.DOCK_FLOATING_GLASS] ?: true,
            clockStyle = prefs[Keys.CLOCK_STYLE].toEnum(ClockStyle.BOLD_EXPRESSIVE),
            use24HourClock = prefs[Keys.USE_24_HOUR] ?: false,
            showDynamicIsland = prefs[Keys.SHOW_DYNAMIC_ISLAND] ?: true,
            accentTheme = prefs[Keys.ACCENT_THEME].toEnum(AccentTheme.AURORA_CYAN),
            activeFocusMode = prefs[Keys.ACTIVE_FOCUS_MODE].toEnum(FocusMode.PERSONAL),
            swipeDownAction = prefs[Keys.SWIPE_DOWN_ACTION].toEnum(GestureAction.SPOTLIGHT_SEARCH),
            doubleTapAction = prefs[Keys.DOUBLE_TAP_ACTION].toEnum(GestureAction.TOGGLE_FOCUS),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            screenBrightness = prefs[Keys.SCREEN_BRIGHTNESS] ?: -1f,
            pinnedHomePackages = decodeOrderedList(prefs[Keys.PINNED_HOME]),
            dockPackages = decodeOrderedList(prefs[Keys.DOCK_PACKAGES]),
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            customLabels = decodeMap(prefs[Keys.CUSTOM_LABELS]),
            quickNote = prefs[Keys.QUICK_NOTE] ?: "Tap to jot a quick focus note or reminder…"
        )
    }

    suspend fun updateConfig(transform: (LauncherConfig) -> LauncherConfig) {
        context.launcherDataStore.edit { prefs ->
            val current = LauncherConfig(
                blendPreset = prefs[Keys.BLEND_PRESET].toEnum(OsBlendPreset.HYBRID_FUSION),
                wallpaperPreset = prefs[Keys.WALLPAPER_PRESET].toEnum(WallpaperPreset.AURORA_GLASS),
                customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
                wallpaperBlurDp = prefs[Keys.WALLPAPER_BLUR] ?: 0f,
                wallpaperDimAlpha = prefs[Keys.WALLPAPER_DIM] ?: 0.16f,
                wallpaperParallax = prefs[Keys.WALLPAPER_PARALLAX] ?: true,
                glassIntensity = prefs[Keys.GLASS_INTENSITY] ?: 0.65f,
                specularBorders = prefs[Keys.SPECULAR_BORDERS] ?: true,
                gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
                iconShape = prefs[Keys.ICON_SHAPE].toEnum(IconShapeStyle.SQUIRCLE),
                iconVisualStyle = prefs[Keys.ICON_VISUAL_STYLE].toEnum(IconVisualStyle.ORIGINAL),
                iconSize = prefs[Keys.ICON_SIZE].toEnum(IconSizeOption.STANDARD),
                showAppLabels = prefs[Keys.SHOW_APP_LABELS] ?: true,
                showDock = prefs[Keys.SHOW_DOCK] ?: true,
                dockFloatingGlass = prefs[Keys.DOCK_FLOATING_GLASS] ?: true,
                clockStyle = prefs[Keys.CLOCK_STYLE].toEnum(ClockStyle.BOLD_EXPRESSIVE),
                use24HourClock = prefs[Keys.USE_24_HOUR] ?: false,
                showDynamicIsland = prefs[Keys.SHOW_DYNAMIC_ISLAND] ?: true,
                accentTheme = prefs[Keys.ACCENT_THEME].toEnum(AccentTheme.AURORA_CYAN),
                activeFocusMode = prefs[Keys.ACTIVE_FOCUS_MODE].toEnum(FocusMode.PERSONAL),
                swipeDownAction = prefs[Keys.SWIPE_DOWN_ACTION].toEnum(GestureAction.SPOTLIGHT_SEARCH),
                doubleTapAction = prefs[Keys.DOUBLE_TAP_ACTION].toEnum(GestureAction.TOGGLE_FOCUS),
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                screenBrightness = prefs[Keys.SCREEN_BRIGHTNESS] ?: -1f,
                pinnedHomePackages = decodeOrderedList(prefs[Keys.PINNED_HOME]),
                dockPackages = decodeOrderedList(prefs[Keys.DOCK_PACKAGES]),
                hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
                customLabels = decodeMap(prefs[Keys.CUSTOM_LABELS]),
                quickNote = prefs[Keys.QUICK_NOTE] ?: "Tap to jot a quick focus note or reminder…"
            )
            val updated = transform(current)
            prefs[Keys.BLEND_PRESET] = updated.blendPreset.name
            prefs[Keys.WALLPAPER_PRESET] = updated.wallpaperPreset.name
            prefs[Keys.CUSTOM_WALLPAPER_PATH] = updated.customWallpaperPath ?: ""
            prefs[Keys.WALLPAPER_BLUR] = updated.wallpaperBlurDp
            prefs[Keys.WALLPAPER_DIM] = updated.wallpaperDimAlpha
            prefs[Keys.WALLPAPER_PARALLAX] = updated.wallpaperParallax
            prefs[Keys.GLASS_INTENSITY] = updated.glassIntensity
            prefs[Keys.SPECULAR_BORDERS] = updated.specularBorders
            prefs[Keys.GRID_COLUMNS] = updated.gridColumns
            prefs[Keys.ICON_SHAPE] = updated.iconShape.name
            prefs[Keys.ICON_VISUAL_STYLE] = updated.iconVisualStyle.name
            prefs[Keys.ICON_SIZE] = updated.iconSize.name
            prefs[Keys.SHOW_APP_LABELS] = updated.showAppLabels
            prefs[Keys.SHOW_DOCK] = updated.showDock
            prefs[Keys.DOCK_FLOATING_GLASS] = updated.dockFloatingGlass
            prefs[Keys.CLOCK_STYLE] = updated.clockStyle.name
            prefs[Keys.USE_24_HOUR] = updated.use24HourClock
            prefs[Keys.SHOW_DYNAMIC_ISLAND] = updated.showDynamicIsland
            prefs[Keys.ACCENT_THEME] = updated.accentTheme.name
            prefs[Keys.ACTIVE_FOCUS_MODE] = updated.activeFocusMode.name
            prefs[Keys.SWIPE_DOWN_ACTION] = updated.swipeDownAction.name
            prefs[Keys.DOUBLE_TAP_ACTION] = updated.doubleTapAction.name
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.SCREEN_BRIGHTNESS] = updated.screenBrightness
            prefs[Keys.PINNED_HOME] = encodeOrderedList(updated.pinnedHomePackages)
            prefs[Keys.DOCK_PACKAGES] = encodeOrderedList(updated.dockPackages)
            prefs[Keys.HIDDEN_PACKAGES] = updated.hiddenPackages
            prefs[Keys.CUSTOM_LABELS] = encodeMap(updated.customLabels)
            prefs[Keys.QUICK_NOTE] = updated.quickNote
        }
    }

    private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T {
        if (this == null) return default
        return runCatching { enumValueOf<T>(this) }.getOrDefault(default)
    }

    private fun encodeOrderedList(items: List<String>): String =
        items.filter { it.isNotBlank() }.joinToString("|")

    private fun decodeOrderedList(raw: String?): List<String> =
        raw?.split("|")?.filter { it.isNotBlank() } ?: emptyList()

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
}
