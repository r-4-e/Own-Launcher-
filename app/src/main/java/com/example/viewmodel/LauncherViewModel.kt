package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.InstalledAppsRepository
import com.example.data.LauncherPreferencesRepository
import com.example.data.SystemActivityMonitor
import com.example.service.AetherFloatingOverlayService
import com.example.model.AccentTheme
import com.example.model.AestheticThemePack
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.CalendarWidgetStyle
import com.example.model.ClockStyle
import com.example.model.CuratedArtwork
import com.example.model.CustomPhotoWidget
import com.example.model.FocusMode
import com.example.model.GestureAction
import com.example.model.GlassTintEffect
import com.example.model.HomeFolder
import com.example.model.HomeLayoutPacker
import com.example.model.HomeWidgetPreset
import com.example.model.HostedAppWidget
import com.example.model.IconShapeStyle
import com.example.model.IconSizeOption
import com.example.model.IconVisualStyle
import com.example.model.LauncherConfig
import com.example.model.LauncherUiState
import com.example.model.OsBlendPreset
import com.example.model.PhotoWidgetFrameStyle
import com.example.model.StudioTab
import com.example.model.WallpaperPreset
import com.example.model.WidgetSizeSpan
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
    private var lastKnownAppPages: Set<Int> = setOf(0)

    init {
        viewModelScope.launch {
            prefsRepo.migrateToOrionFusionIfNeeded()
        }
        observeConfig()
        observeLiveActivity()
        refreshApps()
        refreshDefaultLauncherStatus()
        startTelemetryPolling()
    }

    private fun observeLiveActivity() {
        viewModelScope.launch {
            SystemActivityMonitor.activity.collect { act ->
                _uiState.update { it.copy(liveActivity = act) }
            }
        }
        viewModelScope.launch {
            while (true) {
                runCatching {
                    SystemActivityMonitor.pollDeviceAudioAndCallState(getApplication())
                }
                delay(1500L)
            }
        }
    }

    fun refreshLiveActivityNow() {
        runCatching {
            SystemActivityMonitor.pollDeviceAudioAndCallState(getApplication())
            AetherFloatingOverlayService.sync(getApplication(), _uiState.value.config.alwaysOnOverlayEnabled)
        }
    }

    private fun observeConfig() {
        viewModelScope.launch {
            var didInitialExtract = false
            prefsRepo.configFlow.collect { config ->
                _uiState.update { state ->
                    val updatedApps = state.allApps.map { app ->
                        app.copy(customLabel = config.customLabels[app.packageName])
                    }
                    state.copy(config = config, allApps = updatedApps)
                }
                AetherFloatingOverlayService.sync(getApplication(), config.alwaysOnOverlayEnabled)
                if (!didInitialExtract && config.autoMatchWallpaperColors && config.extractedPrimaryColor == null) {
                    didInitialExtract = true
                    refreshWallpaperPalette(config)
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
            syncHomeAppsAndFolders(apps, forceRebuildFolders = false)
        }
    }

    private fun syncHomeAppsAndFolders(apps: List<AppEntry>, forceRebuildFolders: Boolean) {
        if (apps.isEmpty()) return
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val visibleApps = apps.filter { it.packageName !in cfg.hiddenPackages }
                val visibleSet = visibleApps.map { it.packageName }.toSet()

                val dockList = if (cfg.dockPackages.isEmpty()) {
                    val preferredDock = visibleApps.filter { app ->
                        val lower = app.packageName.lowercase()
                        listOf("dialer", "phone", "messaging", "mms", "chrome", "browser", "camera").any { it in lower }
                    }.take(4).ifEmpty { visibleApps.take(4) }
                    preferredDock.map { it.packageName }
                } else {
                    cfg.dockPackages.filter { it in visibleSet }.ifEmpty { visibleApps.take(4).map { it.packageName } }
                }
                val dockSet = dockList.toSet()

                val shouldBuildFolders = forceRebuildFolders || (cfg.homeFolders.isEmpty() && cfg.autoGroupHomeFolders)
                val folders: List<HomeFolder> = if (shouldBuildFolders) {
                    buildSmartHomeFolders(visibleApps.filter { it.packageName !in dockSet })
                } else {
                    cfg.homeFolders.mapNotNull { folder ->
                        val cleaned = folder.packages.filter { it in visibleSet && it !in dockSet }
                        if (cleaned.isEmpty()) null else folder.copy(packages = cleaned)
                    }
                }

                val folderPkgSet = folders.flatMap { it.packages }.toSet()
                val existingPinned = cfg.pinnedHomePackages.filter {
                    it in visibleSet && it !in dockSet && it !in folderPkgSet
                }
                val existingPinnedSet = existingPinned.toSet()
                val missingVisible = visibleApps
                    .map { it.packageName }
                    .filter { it !in dockSet && it !in folderPkgSet && it !in existingPinnedSet }

                cfg.copy(
                    dockPackages = dockList,
                    homeFolders = folders,
                    pinnedHomePackages = existingPinned + missingVisible
                )
            }
        }
    }

    private fun buildSmartHomeFolders(candidates: List<AppEntry>): List<HomeFolder> {
        val remaining = candidates.toMutableList()
        val folders = mutableListOf<HomeFolder>()

        fun takeFolder(id: String, name: String, minCount: Int = 2, predicate: (AppEntry) -> Boolean) {
            val matched = remaining.filter(predicate)
            if (matched.size >= minCount) {
                remaining.removeAll(matched.toSet())
                folders.add(
                    HomeFolder(
                        id = id,
                        name = name,
                        packages = matched.map { it.packageName }
                    )
                )
            }
        }

        // 1. Google Folder
        takeFolder(id = "folder_google", name = "Google") { app ->
            val pkg = app.packageName.lowercase()
            val lbl = app.label.lowercase()
            pkg.startsWith("com.google.") ||
                pkg.contains("vending") ||
                lbl.startsWith("google") ||
                lbl in setOf("chrome", "gmail", "maps", "drive", "youtube", "photos", "meet", "play store", "files", "keep", "docs", "sheets", "slides")
        }

        // 2. Communications Folder
        takeFolder(id = "folder_comms", name = "Communications") { app ->
            val pkg = app.packageName.lowercase()
            val lbl = app.label.lowercase()
            app.category == AppCategory.SOCIAL ||
                listOf("phone", "dialer", "message", "sms", "mms", "whatsapp", "telegram", "signal", "discord", "slack", "mail", "contact", "chat", "meet", "zoom", "teams")
                    .any { it in pkg || it in lbl }
        }

        // 3. Media Folder
        takeFolder(id = "folder_media", name = "Media") { it.category == AppCategory.MEDIA }

        // 4. Creativity Folder
        takeFolder(id = "folder_creativity", name = "Creativity") { it.category == AppCategory.CREATIVITY }

        // 5. Productivity Folder
        takeFolder(id = "folder_productivity", name = "Productivity") { it.category == AppCategory.PRODUCTIVITY }

        // 6. Utilities Folder (keep a few standalone icons on Home, group if >= 3)
        takeFolder(id = "folder_utilities", name = "Utilities", minCount = 3) {
            it.category == AppCategory.UTILITIES || it.category == AppCategory.SYSTEM
        }

        return folders
    }

    fun rebuildHomeFolders() {
        val apps = _uiState.value.allApps
        syncHomeAppsAndFolders(apps, forceRebuildFolders = true)
        showBanner("iOS Home folders organized")
    }

    fun openFolder(folder: HomeFolder) {
        _uiState.update {
            it.copy(
                expandedFolder = folder,
                showAppDrawer = false,
                showControlCenter = false,
                showSpotlight = false,
                showCustomizationStudio = false,
                showHomeCustomizeSheet = false
            )
        }
    }

    fun dismissFolder() {
        _uiState.update { it.copy(expandedFolder = null) }
    }

    fun renameFolder(folderId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val updated = cfg.homeFolders.map {
                    if (it.id == folderId) it.copy(name = trimmed) else it
                }
                cfg.copy(homeFolders = updated)
            }
            _uiState.update { state ->
                val active = state.expandedFolder
                state.copy(
                    expandedFolder = if (active?.id == folderId) active.copy(name = trimmed) else active
                )
            }
        }
    }

    fun removeAppFromFolder(folderId: String, packageName: String) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val updatedFolders = cfg.homeFolders.mapNotNull { folder ->
                    if (folder.id == folderId) {
                        val nextPkgs = folder.packages - packageName
                        if (nextPkgs.isEmpty()) null else folder.copy(packages = nextPkgs)
                    } else folder
                }
                val nextPinned = if (packageName in cfg.pinnedHomePackages) {
                    cfg.pinnedHomePackages
                } else {
                    cfg.pinnedHomePackages + packageName
                }
                cfg.copy(homeFolders = updatedFolders, pinnedHomePackages = nextPinned)
            }
            _uiState.update { state ->
                val active = state.expandedFolder
                if (active?.id == folderId) {
                    val nextPkgs = active.packages - packageName
                    state.copy(expandedFolder = if (nextPkgs.isEmpty()) null else active.copy(packages = nextPkgs))
                } else state
            }
            showBanner("Moved to Home screen")
        }
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            while (true) {
                runCatching {
                    val torchState = _uiState.value.telemetry.torchEnabled
                    val telemetry = appsRepo.readTelemetry(torchState)
                    _uiState.update { it.copy(telemetry = telemetry) }
                }
                delay(12_000L)
            }
        }
    }

    fun refreshTelemetryNow() {
        viewModelScope.launch {
            runCatching {
                val torchState = _uiState.value.telemetry.torchEnabled
                val telemetry = appsRepo.readTelemetry(torchState)
                _uiState.update { it.copy(telemetry = telemetry) }
            }
        }
    }

    fun refreshDefaultLauncherStatus() {
        val isDefault = appsRepo.isDefaultLauncher()
        _uiState.update { it.copy(isDefaultLauncher = isDefault) }
    }

    fun dismissDefaultLauncherPrompt() {
        _uiState.update { it.copy(defaultLauncherPromptDismissed = true) }
    }

    fun getRequestDefaultLauncherIntent(): Intent? = appsRepo.getRequestDefaultLauncherIntent()

    fun launchApp(app: AppEntry) {
        val launched = appsRepo.launchApp(app.packageName)
        if (!launched) {
            showBanner("Unable to launch ${app.displayName}")
        } else {
            viewModelScope.launch {
                prefsRepo.updateConfig { cfg ->
                    val counts = cfg.appLaunchCounts.toMutableMap()
                    counts[app.packageName] = (counts[app.packageName] ?: 0) + 1
                    cfg.copy(appLaunchCounts = counts)
                }
            }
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
            recordSearchQuery(query)
            appsRepo.openWebSearch(query)
        }
    }

    fun searchMaps(query: String) {
        if (query.isNotBlank()) {
            recordSearchQuery(query)
            appsRepo.openMapsSearch(query)
        }
    }

    fun dialNumber(number: String) {
        if (number.isNotBlank()) {
            appsRepo.openDialer(number)
        }
    }

    fun recordSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val next = (listOf(trimmed) + cfg.recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(6)
                cfg.copy(recentSearches = next)
            }
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            prefsRepo.updateConfig { it.copy(recentSearches = emptyList()) }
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

    fun updateOccupiedAppPages(appPages: Set<Int>) {
        lastKnownAppPages = appPages + 0
    }

    fun openHomeCustomizeSheet() {
        _uiState.update {
            it.copy(
                showHomeCustomizeSheet = true,
                showCustomizationStudio = false,
                showControlCenter = false,
                showSpotlight = false,
                showAppDrawer = false
            )
        }
    }

    fun dismissHomeCustomizeSheet() {
        _uiState.update { it.copy(showHomeCustomizeSheet = false) }
    }

    fun openAppDrawer() {
        _uiState.update {
            it.copy(
                showAppDrawer = true,
                showControlCenter = false,
                showSpotlight = false,
                showCustomizationStudio = false,
                showHomeCustomizeSheet = false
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
                showHomeCustomizeSheet = false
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
                showHomeCustomizeSheet = false,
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
                showHomeCustomizeSheet = false,
                isHomeEditMode = false
            )
        }
    }

    fun selectStudioTab(tab: StudioTab) {
        _uiState.update { it.copy(studioTab = tab) }
    }

    fun openLockScreen() {
        _uiState.update {
            it.copy(
                showLockScreen = true,
                showAppDrawer = false,
                showControlCenter = false,
                showSpotlight = false,
                showCustomizationStudio = false,
                showHomeCustomizeSheet = false
            )
        }
    }

    fun unlockScreen() {
        _uiState.update { it.copy(showLockScreen = false) }
    }

    fun openAddWidgetDialog(existing: CustomPhotoWidget? = null, targetPageIndex: Int = 0) {
        val resolvedPage = existing?.pageIndex ?: targetPageIndex.coerceAtLeast(0)
        _uiState.update {
            it.copy(
                showAddWidgetDialog = true,
                editingWidget = existing,
                pendingWidgetPageIndex = resolvedPage,
                showCustomizationStudio = false,
                showControlCenter = false,
                showSpotlight = false
            )
        }
    }

    fun dismissAddWidgetDialog() {
        _uiState.update { it.copy(showAddWidgetDialog = false, editingWidget = null) }
    }

    fun createNewHomePage(openAddWidgetAfter: Boolean = false, currentTotalHomePages: Int = 1) {
        val nextPageIndex = currentTotalHomePages.coerceIn(1, 15)
        _uiState.update {
            it.copy(
                transientBlankPageIndex = nextPageIndex,
                requestedHomeSubPage = nextPageIndex,
                showCustomizationStudio = false,
                showHomeCustomizeSheet = false,
                showControlCenter = false,
                showSpotlight = false
            )
        }
        if (openAddWidgetAfter) {
            openAddWidgetDialog(existing = null, targetPageIndex = nextPageIndex)
        } else {
            showBanner("Added Page ${nextPageIndex + 1} (auto-deletes if left empty)")
        }
    }

    fun deleteHomePage(pageIndex: Int) {
        if (pageIndex <= 0) return
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val nextCustom = cfg.customWidgets
                    .filterNot { it.pageIndex == pageIndex }
                    .map { w -> if (w.pageIndex > pageIndex) w.copy(pageIndex = w.pageIndex - 1) else w }
                val nextHosted = cfg.hostedAppWidgets
                    .filterNot { it.pageIndex == pageIndex }
                    .map { h -> if (h.pageIndex > pageIndex) h.copy(pageIndex = h.pageIndex - 1) else h }
                val (compactedCustom, compactedHosted) = HomeLayoutPacker.compactEmptyWidgetPages(
                    nextCustom,
                    nextHosted,
                    protectedPages = lastKnownAppPages
                )
                cfg.copy(
                    customWidgets = compactedCustom,
                    hostedAppWidgets = compactedHosted,
                    extraHomePages = 0
                )
            }
            _uiState.update {
                it.copy(
                    transientBlankPageIndex = null,
                    requestedHomeSubPage = (pageIndex - 1).coerceAtLeast(0)
                )
            }
            showBanner("Empty page removed")
        }
    }

    fun consumeRequestedHomeSubPage() {
        _uiState.update { it.copy(requestedHomeSubPage = null) }
    }

    fun setAlwaysOnOverlay(enabled: Boolean) {
        val ctx = getApplication<Application>()
        if (enabled && !SystemActivityMonitor.hasOverlayPermission(ctx)) {
            runCatching {
                ctx.startActivity(SystemActivityMonitor.buildOverlayPermissionIntent(ctx))
            }
            showBanner("Allow \"Display over other apps\" for floating AssistiveTouch")
            return
        }
        updateConfig { it.copy(alwaysOnOverlayEnabled = enabled) }
        AetherFloatingOverlayService.sync(ctx, enabled)
        showBanner(if (enabled) "Floating AssistiveTouch overlay enabled" else "Floating overlay paused")
    }

    fun openOverlayPermissionSettings() {
        val ctx = getApplication<Application>()
        runCatching {
            ctx.startActivity(SystemActivityMonitor.buildOverlayPermissionIntent(ctx))
        }
    }

    fun openNotificationAccessSettings() {
        val ctx = getApplication<Application>()
        runCatching {
            ctx.startActivity(SystemActivityMonitor.buildNotificationAccessIntent())
        }
        showBanner("Enable Aether notification access for live song titles")
    }

    suspend fun persistWidgetImage(uri: Uri): String? =
        appsRepo.persistPickedImage(uri, "widget_img_${System.currentTimeMillis()}_")

    fun saveCustomWidget(widget: CustomPhotoWidget) {
        viewModelScope.launch {
            val safePage = widget.pageIndex.coerceAtLeast(0)
            var isEdit = false
            prefsRepo.updateConfig { cfg ->
                val list = cfg.customWidgets.toMutableList()
                val idx = list.indexOfFirst { it.id == widget.id }
                isEdit = idx >= 0
                val normalized = widget.copy(pageIndex = safePage)
                if (idx >= 0) list[idx] = normalized else list.add(normalized)
                cfg.copy(
                    customWidgets = list,
                    showHomeWidgets = true,
                    extraHomePages = 0
                )
            }
            _uiState.update {
                it.copy(
                    showAddWidgetDialog = false,
                    editingWidget = null,
                    transientBlankPageIndex = null,
                    requestedHomeSubPage = safePage
                )
            }
            showBanner(if (isEdit) "Widget updated" else "Added ${widget.widgetType.title} to Page ${safePage + 1}")
        }
    }

    fun updateWidgetInline(widget: CustomPhotoWidget) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                cfg.copy(
                    customWidgets = cfg.customWidgets.map { if (it.id == widget.id) widget else it }
                )
            }
        }
    }

    fun removeCustomWidget(widgetId: String) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val remaining = cfg.customWidgets.filterNot { it.id == widgetId }
                val (compactedCustom, compactedHosted) = HomeLayoutPacker.compactEmptyWidgetPages(
                    remaining,
                    cfg.hostedAppWidgets,
                    protectedPages = lastKnownAppPages
                )
                cfg.copy(
                    customWidgets = compactedCustom,
                    hostedAppWidgets = compactedHosted,
                    extraHomePages = 0
                )
            }
            _uiState.update {
                it.copy(
                    showAddWidgetDialog = false,
                    editingWidget = null,
                    transientBlankPageIndex = null
                )
            }
            showBanner("Widget removed")
        }
    }

    fun addHostedAppWidget(hosted: HostedAppWidget) {
        viewModelScope.launch {
            val safePage = hosted.pageIndex.coerceAtLeast(0)
            prefsRepo.updateConfig { cfg ->
                val list = cfg.hostedAppWidgets.filterNot { it.appWidgetId == hosted.appWidgetId } + hosted.copy(pageIndex = safePage)
                cfg.copy(
                    hostedAppWidgets = list,
                    showHomeWidgets = true,
                    extraHomePages = 0
                )
            }
            _uiState.update {
                it.copy(
                    showAddWidgetDialog = false,
                    editingWidget = null,
                    transientBlankPageIndex = null,
                    requestedHomeSubPage = safePage
                )
            }
            showBanner("Added ${hosted.label} to Page ${safePage + 1}")
        }
    }

    fun removeHostedAppWidget(appWidgetId: Int) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val remaining = cfg.hostedAppWidgets.filterNot { it.appWidgetId == appWidgetId }
                val (compactedCustom, compactedHosted) = HomeLayoutPacker.compactEmptyWidgetPages(
                    cfg.customWidgets,
                    remaining,
                    protectedPages = lastKnownAppPages
                )
                cfg.copy(
                    customWidgets = compactedCustom,
                    hostedAppWidgets = compactedHosted,
                    extraHomePages = 0
                )
            }
            showBanner("System widget removed")
        }
    }

    fun syncCurrentWallpaperToSystem() {
        val cfg = _uiState.value.config
        val resId = when (cfg.wallpaperPreset) {
            WallpaperPreset.SEPIA_RENAISSANCE -> R.drawable.img_wallpaper_sepia_renaissance
            WallpaperPreset.CRIMSON_VELVET -> R.drawable.img_wallpaper_crimson_velvet
            WallpaperPreset.OCHRE_FRESCO -> R.drawable.img_wallpaper_ochre_fresco
            WallpaperPreset.AURORA_GLASS -> R.drawable.img_wallpaper_aurora_glass
            WallpaperPreset.OBSIDIAN_PRISM -> R.drawable.img_wallpaper_obsidian_prism
            WallpaperPreset.SOLAR_SILK -> R.drawable.img_wallpaper_solar_silk
            WallpaperPreset.CUSTOM_PHOTO -> null
        }
        val filePath = if (cfg.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO) cfg.customWallpaperPath else null
        viewModelScope.launch {
            val ok = appsRepo.applyToSystemWallpaper(resId, filePath)
            showBanner(if (ok) "Applied to phone system wallpaper" else "Unable to update system wallpaper")
        }
    }

    fun dismissAllOverlays() {
        _uiState.update {
            it.copy(
                showAppDrawer = false,
                showControlCenter = false,
                showSpotlight = false,
                showCustomizationStudio = false,
                showHomeCustomizeSheet = false,
                showAddWidgetDialog = false,
                editingWidget = null,
                expandedFolder = null,
                contextMenuApp = null,
                renameTargetApp = null,
                searchQuery = ""
            )
        }
    }

    fun setHomeEditMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isHomeEditMode = enabled,
                showHomeCustomizeSheet = if (!enabled) false else it.showHomeCustomizeSheet,
                transientBlankPageIndex = if (!enabled) null else it.transientBlankPageIndex
            )
        }
        if (!enabled) {
            viewModelScope.launch {
                prefsRepo.updateConfig { cfg ->
                    val (compactedCustom, compactedHosted) = HomeLayoutPacker.compactEmptyWidgetPages(
                        cfg.customWidgets,
                        cfg.hostedAppWidgets,
                        protectedPages = lastKnownAppPages
                    )
                    cfg.copy(
                        customWidgets = compactedCustom,
                        hostedAppWidgets = compactedHosted,
                        extraHomePages = 0
                    )
                }
            }
        }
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
            GestureAction.LOCK_SCREEN -> openLockScreen()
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

    fun applyAestheticThemePack(pack: AestheticThemePack) {
        viewModelScope.launch {
            var updatedConfig = _uiState.value.config
            prefsRepo.updateConfig { cfg ->
                when (pack) {
                    AestheticThemePack.ORIGIN_IOS_FUSION -> cfg.copy(
                        activeThemePack = pack,
                        blendPreset = OsBlendPreset.HYBRID_FUSION,
                        wallpaperPreset = WallpaperPreset.AURORA_GLASS,
                        wallpaperBlurDp = 0f,
                        wallpaperDimAlpha = 0.04f,
                        accentTheme = AccentTheme.AURORA_CYAN,
                        iconShape = IconShapeStyle.SQUIRCLE,
                        iconVisualStyle = IconVisualStyle.RADIANT_GLASS,
                        clockStyle = ClockStyle.BOLD_EXPRESSIVE,
                        glassIntensity = 0.78f,
                        specularBorders = true,
                        dockFloatingGlass = true,
                        showHomeWidgets = true,
                        homeWidgetPreset = HomeWidgetPreset.ORIGIN_ATOMIC,
                        photoWidgetFrameStyle = PhotoWidgetFrameStyle.FROSTED_CARD,
                        calendarWidgetStyle = CalendarWidgetStyle.LIQUID_GLASS,
                        selectedArtwork = CuratedArtwork.CREATION_HANDS,
                        customWidgetPhotoPath = null
                    )
                    AestheticThemePack.SEPIA_RENAISSANCE -> cfg.copy(
                        activeThemePack = pack,
                        blendPreset = OsBlendPreset.LIQUID_GLASS,
                        wallpaperPreset = WallpaperPreset.SEPIA_RENAISSANCE,
                        wallpaperBlurDp = 0f,
                        wallpaperDimAlpha = 0.06f,
                        accentTheme = AccentTheme.SEPIA_BRONZE,
                        iconShape = IconShapeStyle.SQUIRCLE,
                        iconVisualStyle = IconVisualStyle.RADIANT_GLASS,
                        clockStyle = ClockStyle.EDITORIAL_SERIF,
                        glassIntensity = 0.72f,
                        specularBorders = true,
                        dockFloatingGlass = true,
                        showHomeWidgets = true,
                        homeWidgetPreset = HomeWidgetPreset.RENAISSANCE_SUITE,
                        photoWidgetFrameStyle = PhotoWidgetFrameStyle.FROSTED_CARD,
                        calendarWidgetStyle = CalendarWidgetStyle.LIQUID_GLASS,
                        selectedArtwork = CuratedArtwork.OPHELIA,
                        customWidgetPhotoPath = null
                    )
                    AestheticThemePack.CRIMSON_VELVET -> cfg.copy(
                        activeThemePack = pack,
                        blendPreset = OsBlendPreset.LIQUID_GLASS,
                        wallpaperPreset = WallpaperPreset.CRIMSON_VELVET,
                        wallpaperBlurDp = 0f,
                        wallpaperDimAlpha = 0.08f,
                        accentTheme = AccentTheme.CRIMSON_GOLD,
                        iconShape = IconShapeStyle.ROUNDED_SQUARE,
                        iconVisualStyle = IconVisualStyle.VINTAGE_GOLD,
                        clockStyle = ClockStyle.RENAISSANCE_ITALIC,
                        glassIntensity = 0.64f,
                        specularBorders = true,
                        dockFloatingGlass = true,
                        showHomeWidgets = true,
                        homeWidgetPreset = HomeWidgetPreset.BAROQUE_EDITORIAL,
                        photoWidgetFrameStyle = PhotoWidgetFrameStyle.GILDED_GOLD,
                        calendarWidgetStyle = CalendarWidgetStyle.VINTAGE_PARCHMENT,
                        selectedArtwork = CuratedArtwork.GILDED_ROSES,
                        customWidgetPhotoPath = null
                    )
                    AestheticThemePack.OCHRE_FRESCO -> cfg.copy(
                        activeThemePack = pack,
                        blendPreset = OsBlendPreset.HYBRID_FUSION,
                        wallpaperPreset = WallpaperPreset.OCHRE_FRESCO,
                        wallpaperBlurDp = 0f,
                        wallpaperDimAlpha = 0.06f,
                        accentTheme = AccentTheme.OCHRE_AMBER,
                        iconShape = IconShapeStyle.SQUIRCLE,
                        iconVisualStyle = IconVisualStyle.RADIANT_GLASS,
                        clockStyle = ClockStyle.BOLD_EXPRESSIVE,
                        glassIntensity = 0.66f,
                        specularBorders = true,
                        dockFloatingGlass = true,
                        showHomeWidgets = true,
                        homeWidgetPreset = HomeWidgetPreset.ORIGIN_ATOMIC,
                        photoWidgetFrameStyle = PhotoWidgetFrameStyle.SCALLOPED_FLOWER,
                        calendarWidgetStyle = CalendarWidgetStyle.LIQUID_GLASS,
                        selectedArtwork = CuratedArtwork.FRESCO_CLOUDS,
                        customWidgetPhotoPath = null
                    )
                    AestheticThemePack.AURORA_GLASS -> cfg.copy(
                        activeThemePack = pack,
                        blendPreset = OsBlendPreset.LIQUID_GLASS,
                        wallpaperPreset = WallpaperPreset.OBSIDIAN_PRISM,
                        wallpaperBlurDp = 0f,
                        wallpaperDimAlpha = 0.04f,
                        accentTheme = AccentTheme.ELECTRIC_VIOLET,
                        iconShape = IconShapeStyle.SQUIRCLE,
                        iconVisualStyle = IconVisualStyle.RADIANT_GLASS,
                        clockStyle = ClockStyle.MODERN_GEOMETRIC,
                        glassIntensity = 0.82f,
                        specularBorders = true,
                        dockFloatingGlass = true,
                        showHomeWidgets = true,
                        homeWidgetPreset = HomeWidgetPreset.ORIGIN_ATOMIC,
                        photoWidgetFrameStyle = PhotoWidgetFrameStyle.FROSTED_CARD,
                        calendarWidgetStyle = CalendarWidgetStyle.LIQUID_GLASS,
                        selectedArtwork = CuratedArtwork.CREATION_HANDS,
                        customWidgetPhotoPath = null
                    )
                    AestheticThemePack.MATERIAL_EXPRESSIVE -> cfg.copy(
                        activeThemePack = pack,
                        blendPreset = OsBlendPreset.MATERIAL_EXPRESSIVE,
                        wallpaperPreset = WallpaperPreset.SOLAR_SILK,
                        wallpaperBlurDp = 0f,
                        wallpaperDimAlpha = 0.04f,
                        accentTheme = AccentTheme.SOLAR_CORAL,
                        iconShape = IconShapeStyle.SCALLOPED,
                        iconVisualStyle = IconVisualStyle.RADIANT_GLASS,
                        clockStyle = ClockStyle.BOLD_EXPRESSIVE,
                        glassIntensity = 0.60f,
                        specularBorders = true,
                        dockFloatingGlass = true,
                        showHomeWidgets = true,
                        homeWidgetPreset = HomeWidgetPreset.FRESCO_EXPRESSIVE,
                        photoWidgetFrameStyle = PhotoWidgetFrameStyle.SCALLOPED_FLOWER,
                        calendarWidgetStyle = CalendarWidgetStyle.LIQUID_GLASS,
                        selectedArtwork = CuratedArtwork.SUNBEAMS,
                        customWidgetPhotoPath = null
                    )
                }.also { updatedConfig = it }
            }
            refreshWallpaperPalette(updatedConfig)
            showBanner("Applied ${pack.title}")
        }
    }

    fun applyBlendPreset(preset: OsBlendPreset) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                when (preset) {
                    OsBlendPreset.LIQUID_GLASS -> cfg.copy(
                        blendPreset = preset,
                        iconShape = IconShapeStyle.SQUIRCLE,
                        iconVisualStyle = IconVisualStyle.RADIANT_GLASS,
                        clockStyle = ClockStyle.EDITORIAL_SERIF,
                        glassIntensity = 0.80f,
                        specularBorders = true,
                        dockFloatingGlass = true
                    )
                    OsBlendPreset.MATERIAL_EXPRESSIVE -> cfg.copy(
                        blendPreset = preset,
                        iconShape = IconShapeStyle.CIRCLE,
                        iconVisualStyle = IconVisualStyle.ORIGINAL,
                        clockStyle = ClockStyle.BOLD_EXPRESSIVE,
                        glassIntensity = 0.56f,
                        specularBorders = true,
                        dockFloatingGlass = false
                    )
                    OsBlendPreset.HYBRID_FUSION -> cfg.copy(
                        blendPreset = preset,
                        iconShape = IconShapeStyle.SQUIRCLE,
                        iconVisualStyle = IconVisualStyle.RADIANT_GLASS,
                        clockStyle = ClockStyle.BOLD_EXPRESSIVE,
                        glassIntensity = 0.78f,
                        specularBorders = true,
                        dockFloatingGlass = true
                    )
                }
            }
            showBanner("Applied ${preset.title}")
        }
    }

    fun cycleCuratedArtwork() {
        val entries = CuratedArtwork.entries
        val current = _uiState.value.config.selectedArtwork
        val next = entries[(entries.indexOf(current) + 1) % entries.size]
        viewModelScope.launch {
            prefsRepo.updateConfig {
                it.copy(selectedArtwork = next, customWidgetPhotoPath = null)
            }
        }
        showBanner("Artwork: ${next.title}")
    }

    fun onCustomWidgetPhotoPicked(uri: Uri) {
        viewModelScope.launch {
            val savedPath = appsRepo.persistPickedImage(uri, "custom_widget_")
            if (savedPath != null) {
                prefsRepo.updateConfig { it.copy(customWidgetPhotoPath = savedPath) }
                showBanner("Widget photo updated")
            } else {
                showBanner("Could not load selected image")
            }
        }
    }

    fun updateDailyQuote(quote: String) {
        viewModelScope.launch {
            prefsRepo.updateConfig { it.copy(dailyQuote = quote) }
        }
    }

    fun updateConfig(transform: (LauncherConfig) -> LauncherConfig) {
        viewModelScope.launch {
            val prev = _uiState.value.config
            var nextConfig = prev
            prefsRepo.updateConfig { cfg ->
                transform(cfg).also { nextConfig = it }
            }
            val wallpaperChanged = nextConfig.wallpaperPreset != prev.wallpaperPreset ||
                nextConfig.customWallpaperPath != prev.customWallpaperPath
            val enabledAuto = nextConfig.autoMatchWallpaperColors && !prev.autoMatchWallpaperColors
            if (wallpaperChanged || (enabledAuto && nextConfig.extractedPrimaryColor == null)) {
                refreshWallpaperPalette(nextConfig)
            }
        }
    }

    fun selectManualAccentTheme(accent: AccentTheme) {
        updateConfig {
            it.copy(
                accentTheme = accent,
                autoMatchWallpaperColors = false
            )
        }
    }

    fun setAutoMatchWallpaperColors(enabled: Boolean) {
        viewModelScope.launch {
            val current = _uiState.value.config
            prefsRepo.updateConfig { it.copy(autoMatchWallpaperColors = enabled) }
            if (enabled) {
                refreshWallpaperPalette(current)
                showBanner("Auto-matched colors from wallpaper")
            }
        }
    }

    private fun refreshWallpaperPalette(cfg: LauncherConfig) {
        val resId = when (cfg.wallpaperPreset) {
            WallpaperPreset.SEPIA_RENAISSANCE -> R.drawable.img_wallpaper_sepia_renaissance
            WallpaperPreset.CRIMSON_VELVET -> R.drawable.img_wallpaper_crimson_velvet
            WallpaperPreset.OCHRE_FRESCO -> R.drawable.img_wallpaper_ochre_fresco
            WallpaperPreset.AURORA_GLASS -> R.drawable.img_wallpaper_aurora_glass
            WallpaperPreset.OBSIDIAN_PRISM -> R.drawable.img_wallpaper_obsidian_prism
            WallpaperPreset.SOLAR_SILK -> R.drawable.img_wallpaper_solar_silk
            WallpaperPreset.CUSTOM_PHOTO -> null
        }
        val filePath = if (cfg.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO) cfg.customWallpaperPath else null
        viewModelScope.launch {
            val palette = appsRepo.extractWallpaperPalette(resId, filePath)
            if (palette != null) {
                prefsRepo.updateConfig {
                    it.copy(
                        extractedPrimaryColor = palette.first,
                        extractedSecondaryColor = palette.second
                    )
                }
            }
        }
    }

    fun onCustomWallpaperPicked(uri: Uri) {
        viewModelScope.launch {
            val savedPath = appsRepo.persistPickedWallpaper(uri)
            if (savedPath != null) {
                val palette = appsRepo.extractWallpaperPalette(null, savedPath)
                prefsRepo.updateConfig {
                    it.copy(
                        wallpaperPreset = WallpaperPreset.CUSTOM_PHOTO,
                        customWallpaperPath = savedPath,
                        extractedPrimaryColor = palette?.first ?: it.extractedPrimaryColor,
                        extractedSecondaryColor = palette?.second ?: it.extractedSecondaryColor
                    )
                }
                showBanner(
                    if (_uiState.value.config.autoMatchWallpaperColors && palette != null) {
                        "Wallpaper & auto colors updated"
                    } else {
                        "Custom wallpaper applied"
                    }
                )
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
                val maxDock = cfg.dockIconCount.coerceIn(3, 5)
                val list = cfg.dockPackages.toMutableList()
                if (app.packageName in list) {
                    list.remove(app.packageName)
                } else {
                    while (list.size >= maxDock) list.removeAt(list.lastIndex)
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
                val updatedFolders = cfg.homeFolders.mapNotNull { folder ->
                    val remaining = folder.packages - app.packageName
                    if (remaining.isEmpty()) null else folder.copy(packages = remaining)
                }
                cfg.copy(
                    hiddenPackages = hidden,
                    homeFolders = updatedFolders,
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
        val live = _uiState.value.liveActivity
        if (live.hasActiveMediaSession || live.isMusicPlaying) {
            SystemActivityMonitor.playPause(getApplication())
            viewModelScope.launch {
                delay(180L)
                SystemActivityMonitor.pollDeviceAudioAndCallState(getApplication())
            }
            return
        }
        val tracks = listOf(
            "Ambient Glass" to "Spatial Focus Mix",
            "Liquid Horizon" to "iOS 26 Soundscape",
            "Material Pulse" to "Expressive Synth"
        )
        _uiState.update { state ->
            state.copy(timerState = state.timerState.copy(mediaPlaying = !state.timerState.mediaPlaying))
        }
        if (_uiState.value.timerState.trackTitle.isBlank()) {
            val first = tracks.first()
            _uiState.update {
                it.copy(timerState = it.timerState.copy(trackTitle = first.first, trackArtist = first.second))
            }
        }
    }

    fun skipTrack() {
        val live = _uiState.value.liveActivity
        if (live.hasActiveMediaSession || live.isMusicPlaying) {
            SystemActivityMonitor.skipNext(getApplication())
            viewModelScope.launch {
                delay(220L)
                SystemActivityMonitor.pollDeviceAudioAndCallState(getApplication())
            }
            return
        }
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

    fun previousTrack() {
        val live = _uiState.value.liveActivity
        if (live.hasActiveMediaSession || live.isMusicPlaying) {
            SystemActivityMonitor.skipPrevious(getApplication())
            viewModelScope.launch {
                delay(220L)
                SystemActivityMonitor.pollDeviceAudioAndCallState(getApplication())
            }
            return
        }
        val tracks = listOf(
            "Ambient Glass" to "Spatial Focus Mix",
            "Liquid Horizon" to "iOS 26 Soundscape",
            "Material Pulse" to "Expressive Synth"
        )
        _uiState.update { state ->
            val idx = tracks.indexOfFirst { it.first == state.timerState.trackTitle }.coerceAtLeast(0)
            val prev = tracks[(idx - 1 + tracks.size) % tracks.size]
            state.copy(
                timerState = state.timerState.copy(
                    trackTitle = prev.first,
                    trackArtist = prev.second,
                    mediaPlaying = true
                )
            )
        }
    }

    fun evaluateQuickMath(expr: String): String? {
        val unitResult = evaluateSmartUnitConversion(expr)
        if (unitResult != null) return unitResult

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

    private fun evaluateSmartUnitConversion(raw: String): String? {
        val m = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*(km|mi|kg|lb|lbs|c|f|cm|in)\s*(?:to|in)?\s*(km|mi|kg|lb|lbs|c|f|cm|in)?\s*$""", RegexOption.IGNORE_CASE)
            .matchEntire(raw) ?: return null
        val value = m.groupValues[1].toDoubleOrNull() ?: return null
        val from = m.groupValues[2].lowercase()
        val to = m.groupValues[3].lowercase()
        val (converted, unitLabel) = when (from) {
            "km" -> if (to.isEmpty() || to == "mi") (value * 0.621371) to "mi" else return null
            "mi" -> if (to.isEmpty() || to == "km") (value * 1.60934) to "km" else return null
            "kg" -> if (to.isEmpty() || to == "lb" || to == "lbs") (value * 2.20462) to "lb" else return null
            "lb", "lbs" -> if (to.isEmpty() || to == "kg") (value * 0.453592) to "kg" else return null
            "c" -> if (to.isEmpty() || to == "f") (value * 9.0 / 5.0 + 32.0) to "°F" else return null
            "f" -> if (to.isEmpty() || to == "c") ((value - 32.0) * 5.0 / 9.0) to "°C" else return null
            "cm" -> if (to.isEmpty() || to == "in") (value * 0.393701) to "in" else return null
            "in" -> if (to.isEmpty() || to == "cm") (value * 2.54) to "cm" else return null
            else -> return null
        }
        val formatted = String.format(java.util.Locale.US, "%.2f", converted).trimEnd('0').trimEnd('.')
        return "$formatted $unitLabel"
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
