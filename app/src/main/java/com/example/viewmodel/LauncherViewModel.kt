package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.InstalledAppsRepository
import com.example.data.LauncherPreferencesRepository
import com.example.model.AccentTheme
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.ClockStyle
import com.example.model.FocusMode
import com.example.model.GestureAction
import com.example.model.IconShapeStyle
import com.example.model.IconSizeOption
import com.example.model.IconVisualStyle
import com.example.model.LauncherConfig
import com.example.model.LauncherUiState
import com.example.model.OsBlendPreset
import com.example.model.StudioTab
import com.example.model.WallpaperPreset
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = LauncherPreferencesRepository(application)
    private val appsRepo = InstalledAppsRepository(application)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var bannerJob: Job? = null

    init {
        observeConfig()
        refreshApps()
        startTelemetryPolling()
    }

    private fun observeConfig() {
        viewModelScope.launch {
            prefsRepo.configFlow.collect { config ->
                _uiState.update { state ->
                    val updatedApps = state.allApps.map { app ->
                        app.copy(customLabel = config.customLabels[app.packageName])
                    }
                    state.copy(config = config, allApps = updatedApps)
                }
            }
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            val currentLabels = _uiState.value.config.customLabels
            val (apps, icons) = appsRepo.loadInstalledApps(currentLabels)
            _uiState.update { state ->
                state.copy(
                    allApps = apps,
                    appIcons = icons,
                    isLoadingApps = false
                )
            }
            seedDefaultPinsIfEmpty(apps)
        }
    }

    private fun seedDefaultPinsIfEmpty(apps: List<AppEntry>) {
        if (apps.isEmpty()) return
        viewModelScope.launch {
            val currentConfig = _uiState.value.config
            if (currentConfig.pinnedHomePackages.isEmpty() && currentConfig.dockPackages.isEmpty()) {
                val preferredDock = apps.filter { app ->
                    val lower = app.packageName.lowercase()
                    listOf("dialer", "phone", "messaging", "mms", "chrome", "browser", "camera").any { it in lower }
                }.take(4).ifEmpty { apps.take(4) }

                val dockSet = preferredDock.map { it.packageName }
                val remaining = apps.filter { it.packageName !in dockSet }.take(8).map { it.packageName }

                prefsRepo.updateConfig { cfg ->
                    if (cfg.pinnedHomePackages.isEmpty() && cfg.dockPackages.isEmpty()) {
                        cfg.copy(dockPackages = dockSet, pinnedHomePackages = remaining)
                    } else cfg
                }
            }
        }
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            while (true) {
                val torchState = _uiState.value.telemetry.torchEnabled
                val telemetry = appsRepo.readTelemetry(torchState)
                _uiState.update { it.copy(telemetry = telemetry) }
                delay(12_000L)
            }
        }
    }

    fun refreshTelemetryNow() {
        val torchState = _uiState.value.telemetry.torchEnabled
        _uiState.update { it.copy(telemetry = appsRepo.readTelemetry(torchState)) }
    }

    fun launchApp(app: AppEntry) {
        val launched = appsRepo.launchApp(app.packageName)
        if (!launched) {
            showBanner("Unable to launch ${app.displayName}")
        } else {
            dismissAllOverlays()
        }
    }

    fun openAppInfo(app: AppEntry) {
        _uiState.update { it.copy(contextMenuApp = null) }
        appsRepo.openAppInfo(app.packageName)
    }

    fun openDefaultLauncherSettings() {
        appsRepo.openDefaultLauncherSettings()
    }

    fun openSystemSettings(action: String = Settings.ACTION_SETTINGS) {
        appsRepo.openSystemSettings(action)
    }

    fun openCamera() {
        appsRepo.openCameraApp()
    }

    fun searchWeb(query: String) {
        if (query.isNotBlank()) {
            appsRepo.openWebSearch(query)
        }
    }

    fun toggleTorch() {
        val next = !_uiState.value.telemetry.torchEnabled
        val ok = appsRepo.toggleTorch(next)
        if (ok) {
            _uiState.update { it.copy(telemetry = it.telemetry.copy(torchEnabled = next)) }
        } else {
            showBanner("Flashlight unavailable on this device")
        }
    }

    fun setMediaVolume(volume: Int) {
        appsRepo.setMediaVolume(volume)
        _uiState.update { it.copy(telemetry = it.telemetry.copy(mediaVolume = volume)) }
    }

    fun setWindowBrightness(brightness: Float) {
        viewModelScope.launch {
            prefsRepo.updateConfig { it.copy(screenBrightness = brightness.coerceIn(0.05f, 1f)) }
        }
    }

    fun resetWindowBrightnessToSystem() {
        viewModelScope.launch {
            prefsRepo.updateConfig { it.copy(screenBrightness = -1f) }
        }
    }

    fun toggleIslandExpanded() {
        _uiState.update { it.copy(isIslandExpanded = !it.isIslandExpanded) }
    }

    fun collapseIsland() {
        _uiState.update { it.copy(isIslandExpanded = false) }
    }

    fun openAppDrawer() {
        _uiState.update {
            it.copy(
                showAppDrawer = true,
                showControlCenter = false,
                showSpotlight = false,
                showCustomizationStudio = false,
                isIslandExpanded = false
            )
        }
    }

    fun openControlCenter() {
        refreshTelemetryNow()
        _uiState.update {
            it.copy(
                showControlCenter = true,
                showAppDrawer = false,
                showSpotlight = false,
                showCustomizationStudio = false,
                isIslandExpanded = false
            )
        }
    }

    fun openSpotlight() {
        _uiState.update {
            it.copy(
                showSpotlight = true,
                showAppDrawer = false,
                showControlCenter = false,
                showCustomizationStudio = false,
                isIslandExpanded = false,
                searchQuery = ""
            )
        }
    }

    fun openCustomizationStudio(tab: StudioTab = StudioTab.PRESETS) {
        _uiState.update {
            it.copy(
                showCustomizationStudio = true,
                studioTab = tab,
                showAppDrawer = false,
                showControlCenter = false,
                showSpotlight = false,
                isIslandExpanded = false,
                isHomeEditMode = false
            )
        }
    }

    fun selectStudioTab(tab: StudioTab) {
        _uiState.update { it.copy(studioTab = tab) }
    }

    fun dismissAllOverlays() {
        _uiState.update {
            it.copy(
                showAppDrawer = false,
                showControlCenter = false,
                showSpotlight = false,
                showCustomizationStudio = false,
                isIslandExpanded = false,
                contextMenuApp = null,
                renameTargetApp = null,
                searchQuery = ""
            )
        }
    }

    fun setHomeEditMode(enabled: Boolean) {
        _uiState.update { it.copy(isHomeEditMode = enabled) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectDrawerCategory(category: AppCategory?) {
        _uiState.update { it.copy(selectedDrawerCategory = category) }
    }

    fun showContextMenu(app: AppEntry) {
        _uiState.update { it.copy(contextMenuApp = app) }
    }

    fun dismissContextMenu() {
        _uiState.update { it.copy(contextMenuApp = null) }
    }

    fun openRenameDialog(app: AppEntry) {
        _uiState.update { it.copy(contextMenuApp = null, renameTargetApp = app) }
    }

    fun dismissRenameDialog() {
        _uiState.update { it.copy(renameTargetApp = null) }
    }

    fun triggerGestureAction(action: GestureAction) {
        when (action) {
            GestureAction.CONTROL_CENTER -> openControlCenter()
            GestureAction.SPOTLIGHT_SEARCH -> openSpotlight()
            GestureAction.APP_DRAWER -> openAppDrawer()
            GestureAction.TOGGLE_FOCUS -> cycleFocusMode()
            GestureAction.CUSTOMIZATION_STUDIO -> openCustomizationStudio()
        }
    }

    fun cycleFocusMode() {
        val modes = FocusMode.entries
        val current = _uiState.value.config.activeFocusMode
        val next = modes[(modes.indexOf(current) + 1) % modes.size]
        setFocusMode(next)
        showBanner("Focus: ${next.title}")
    }

    fun setFocusMode(mode: FocusMode) {
        viewModelScope.launch {
            prefsRepo.updateConfig { it.copy(activeFocusMode = mode) }
        }
    }

    fun applyBlendPreset(preset: OsBlendPreset) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                when (preset) {
                    OsBlendPreset.LIQUID_GLASS -> cfg.copy(
                        blendPreset = preset,
                        iconShape = IconShapeStyle.SQUIRCLE,
                        iconVisualStyle = IconVisualStyle.LIQUID_GLASS,
                        clockStyle = ClockStyle.EDITORIAL_SERIF,
                        glassIntensity = 0.82f,
                        specularBorders = true,
                        dockFloatingGlass = true,
                        showDynamicIsland = true
                    )
                    OsBlendPreset.MATERIAL_EXPRESSIVE -> cfg.copy(
                        blendPreset = preset,
                        iconShape = IconShapeStyle.CIRCLE,
                        iconVisualStyle = IconVisualStyle.MONOCHROME_TONAL,
                        clockStyle = ClockStyle.BOLD_EXPRESSIVE,
                        glassIntensity = 0.42f,
                        specularBorders = false,
                        dockFloatingGlass = false,
                        showDynamicIsland = true
                    )
                    OsBlendPreset.HYBRID_FUSION -> cfg.copy(
                        blendPreset = preset,
                        iconShape = IconShapeStyle.SQUIRCLE,
                        iconVisualStyle = IconVisualStyle.ORIGINAL,
                        clockStyle = ClockStyle.BOLD_EXPRESSIVE,
                        glassIntensity = 0.65f,
                        specularBorders = true,
                        dockFloatingGlass = true,
                        showDynamicIsland = true
                    )
                }
            }
            showBanner("Applied ${preset.title}")
        }
    }

    fun updateConfig(transform: (LauncherConfig) -> LauncherConfig) {
        viewModelScope.launch {
            prefsRepo.updateConfig(transform)
        }
    }

    fun onCustomWallpaperPicked(uri: Uri) {
        viewModelScope.launch {
            val savedPath = appsRepo.persistPickedWallpaper(uri)
            if (savedPath != null) {
                prefsRepo.updateConfig {
                    it.copy(
                        wallpaperPreset = WallpaperPreset.CUSTOM_PHOTO,
                        customWallpaperPath = savedPath
                    )
                }
                showBanner("Custom wallpaper applied")
            } else {
                showBanner("Could not load selected image")
            }
        }
    }

    fun togglePinToHome(app: AppEntry) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val list = cfg.pinnedHomePackages.toMutableList()
                if (app.packageName in list) {
                    list.remove(app.packageName)
                } else {
                    list.add(app.packageName)
                }
                cfg.copy(pinnedHomePackages = list)
            }
            _uiState.update { it.copy(contextMenuApp = null) }
        }
    }

    fun toggleDockApp(app: AppEntry) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val list = cfg.dockPackages.toMutableList()
                if (app.packageName in list) {
                    list.remove(app.packageName)
                } else {
                    if (list.size >= 5) list.removeAt(list.lastIndex)
                    list.add(app.packageName)
                }
                cfg.copy(dockPackages = list)
            }
            _uiState.update { it.copy(contextMenuApp = null) }
        }
    }

    fun toggleHideApp(app: AppEntry) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val hidden = cfg.hiddenPackages.toMutableSet()
                if (app.packageName in hidden) hidden.remove(app.packageName) else hidden.add(app.packageName)
                cfg.copy(
                    hiddenPackages = hidden,
                    pinnedHomePackages = cfg.pinnedHomePackages - app.packageName,
                    dockPackages = cfg.dockPackages - app.packageName
                )
            }
            _uiState.update { it.copy(contextMenuApp = null) }
        }
    }

    fun renameApp(app: AppEntry, newName: String) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val updated = cfg.customLabels.toMutableMap()
                val trimmed = newName.trim()
                if (trimmed.isEmpty() || trimmed == app.label) {
                    updated.remove(app.packageName)
                } else {
                    updated[app.packageName] = trimmed
                }
                cfg.copy(customLabels = updated)
            }
            _uiState.update { it.copy(renameTargetApp = null) }
        }
    }

    fun updateQuickNote(note: String) {
        viewModelScope.launch {
            prefsRepo.updateConfig { it.copy(quickNote = note) }
        }
    }

    // Dynamic Island Live Focus Timer & Media controls
    fun toggleFocusTimer() {
        val currentlyRunning = _uiState.value.timerState.isRunning
        if (currentlyRunning) {
            timerJob?.cancel()
            _uiState.update { it.copy(timerState = it.timerState.copy(isRunning = false)) }
        } else {
            _uiState.update { it.copy(timerState = it.timerState.copy(isRunning = true)) }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_uiState.value.timerState.isRunning && _uiState.value.timerState.remainingSeconds > 0) {
                    delay(1000L)
                    _uiState.update { state ->
                        val next = (state.timerState.remainingSeconds - 1).coerceAtLeast(0)
                        state.copy(
                            timerState = state.timerState.copy(
                                remainingSeconds = next,
                                isRunning = next > 0
                            )
                        )
                    }
                }
            }
        }
    }

    fun resetFocusTimer() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                timerState = it.timerState.copy(
                    isRunning = false,
                    remainingSeconds = it.timerState.totalSeconds
                )
            )
        }
    }

    fun toggleMediaPlay() {
        val tracks = listOf(
            "Ambient Glass" to "Spatial Focus Mix",
            "Liquid Horizon" to "iOS 26 Soundscape",
            "Material Pulse" to "Expressive Synth"
        )
        _uiState.update { state ->
            state.copy(timerState = state.timerState.copy(mediaPlaying = !state.timerState.mediaPlaying))
        }
        // Keep track list accessible on skip
        if (_uiState.value.timerState.trackTitle.isBlank()) {
            val first = tracks.first()
            _uiState.update {
                it.copy(timerState = it.timerState.copy(trackTitle = first.first, trackArtist = first.second))
            }
        }
    }

    fun skipTrack() {
        val tracks = listOf(
            "Ambient Glass" to "Spatial Focus Mix",
            "Liquid Horizon" to "iOS 26 Soundscape",
            "Material Pulse" to "Expressive Synth"
        )
        _uiState.update { state ->
            val idx = tracks.indexOfFirst { it.first == state.timerState.trackTitle }
            val next = tracks[(idx + 1) % tracks.size]
            state.copy(
                timerState = state.timerState.copy(
                    trackTitle = next.first,
                    trackArtist = next.second,
                    mediaPlaying = true
                )
            )
        }
    }

    fun evaluateQuickMath(expr: String): String? {
        val cleaned = expr.trim().replace("×", "*").replace("÷", "/").replace(" ", "")
        if (cleaned.length < 3 || !cleaned.any { it in "+-*/" }) return null
        if (!cleaned.all { it.isDigit() || it in "+-*/.()" }) return null
        return runCatching {
            val value = MathParser(cleaned).parse()
            if (value.isNaN() || value.isInfinite()) return null
            if (value % 1.0 == 0.0) value.toLong().toString()
            else String.format("%.4f", value).trimEnd('0').trimEnd('.')
        }.getOrNull()
    }

    fun showBanner(message: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBannerMessage = message) }
        bannerJob = viewModelScope.launch {
            delay(2400L)
            _uiState.update { it.copy(statusBannerMessage = null) }
        }
    }

    private class MathParser(private val s: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < s.length) s[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < s.length) throw IllegalArgumentException("Unexpected char")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> x /= parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            val startPos = pos
            val x: Double = if (eat('('.code)) {
                val inner = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing )")
                inner
            } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                s.substring(startPos, pos).toDouble()
            } else {
                throw IllegalArgumentException("Unexpected char")
            }
            return x
        }
    }
}
