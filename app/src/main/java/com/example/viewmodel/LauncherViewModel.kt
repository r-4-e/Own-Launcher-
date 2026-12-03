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
import com.example.security.LockSecurityUtils
import com.example.service.AetherFloatingOverlayService
import com.example.service.AetherLockCoordinator
import com.example.service.AetherLockScreenService
import com.example.ui.components.warmLockDepthCutoutCache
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
import com.example.model.HomeWidgetType
import com.example.model.HostedAppWidget
import com.example.model.IconShapeStyle
import com.example.model.IconSizeOption
import com.example.model.IconVisualStyle
import com.example.model.LauncherConfig
import com.example.model.LauncherUiState
import com.example.model.LockScreenNotification
import com.example.model.LockWallpaperPreset
import com.example.model.OsBlendPreset
import com.example.model.PhotoWidgetFrameStyle
import com.example.model.StudioTab
import com.example.model.WallpaperPreset
import com.example.model.WidgetSizeSpan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = LauncherPreferencesRepository(application)
    private val appsRepo = InstalledAppsRepository(application)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var bannerJob: Job? = null
    private var lastKnownAppPages: Set<Int> = setOf(0)
    private var lastAppsLoadElapsedMs: Long = 0L

    init {
        viewModelScope.launch {
            prefsRepo.migrateToOrionFusionIfNeeded()
            if (prefsRepo.shouldRunInitialSystemLockSync()) {
                val ok = appsRepo.applyToSystemLockWallpaper(R.drawable.img_lock_creation_hands, null)
                if (ok) {
                    prefsRepo.markInitialSystemLockSyncDone()
                }
            }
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
                    withContext(Dispatchers.IO) {
                        SystemActivityMonitor.pollDeviceAudioAndCallState(getApplication())
                    }
                }
                delay(2500L)
            }
        }
    }

    fun refreshLiveActivityNow() {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    SystemActivityMonitor.pollDeviceAudioAndCallState(getApplication())
                }
                AetherFloatingOverlayService.sync(getApplication(), _uiState.value.config.alwaysOnOverlayEnabled)
                AetherLockScreenService.sync(getApplication(), _uiState.value.config.defaultLockScreenEnabled)
            }
        }
    }

    private fun observeConfig() {
        viewModelScope.launch {
            var didInitialExtract = false
            var lastCustomLabels: Map<String, String>? = null
            var lastOverlayEnabled: Boolean? = null
            var lastLockServiceEnabled: Boolean? = null
            prefsRepo.configFlow.collect { config ->
                val labelsChanged = lastCustomLabels != config.customLabels
                lastCustomLabels = config.customLabels
                _uiState.update { state ->
                    val nextApps = if (labelsChanged && state.allApps.isNotEmpty()) {
                        state.allApps.map { app ->
                            val nextLabel = config.customLabels[app.packageName]
                            if (app.customLabel == nextLabel) app else app.copy(customLabel = nextLabel)
                        }
                    } else {
                        state.allApps
                    }
                    state.copy(config = config, allApps = nextApps)
                }
                if (lastOverlayEnabled != config.alwaysOnOverlayEnabled) {
                    lastOverlayEnabled = config.alwaysOnOverlayEnabled
                    AetherFloatingOverlayService.sync(getApplication(), config.alwaysOnOverlayEnabled)
                }
                AetherLockCoordinator.isLockEnabled = config.defaultLockScreenEnabled
                if (lastLockServiceEnabled != config.defaultLockScreenEnabled) {
                    lastLockServiceEnabled = config.defaultLockScreenEnabled
                    AetherLockScreenService.sync(getApplication(), config.defaultLockScreenEnabled)
                }
                if (config.lockDepthEffect) {
                    launch(Dispatchers.Default) {
                        warmLockDepthCutoutCache(getApplication(), config)
                    }
                }
                if (!didInitialExtract && config.autoMatchWallpaperColors && config.extractedPrimaryColor == null) {
                    didInitialExtract = true
                    refreshWallpaperPalette(config)
                }
            }
        }
    }

    fun refreshAppsIfStale(maxAgeMs: Long = 45_000L) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (_uiState.value.allApps.isEmpty() || now - lastAppsLoadElapsedMs >= maxAgeMs) {
            refreshApps()
        }
    }

    fun refreshApps() {
        lastAppsLoadElapsedMs = android.os.SystemClock.elapsedRealtime()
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

        fun takeFolder(
            id: String,
            name: String,
            orderIndex: Int,
            minCount: Int = 2,
            predicate: (AppEntry) -> Boolean
        ) {
            val matched = remaining.filter(predicate).take(LockSecurityUtils.MAX_FOLDER_APPS)
            if (matched.size >= minCount) {
                remaining.removeAll(matched.toSet())
                folders.add(
                    HomeFolder(
                        id = id,
                        name = name,
                        packages = matched.map { it.packageName },
                        isLarge2x2 = false,
                        pageIndex = 0,
                        orderIndex = orderIndex
                    )
                )
            }
        }

        // 1. Essential Google Suite (leave high-frequency standalone icons like Gmail/YouTube/Photos/Chrome scattered on Home)
        takeFolder(id = "folder_google", name = "Google", orderIndex = 6) { app ->
            val pkg = app.packageName.lowercase()
            val lbl = app.label.lowercase()
            val excludedStandalone = lbl in setOf("gmail", "youtube", "photos", "chrome") ||
                "youtube" in pkg || "gm" == pkg.substringAfterLast('.')
            !excludedStandalone && (
                pkg.contains("googlequicksearchbox") ||
                    pkg.contains("vending") ||
                    pkg.contains("apps.maps") ||
                    pkg.contains("apps.docs") ||
                    pkg.contains("apps.tachyon") ||
                    lbl in setOf("google", "maps", "drive", "play store", "keep", "docs", "sheets", "slides", "meet")
                )
        }

        // 2. Daily Use Essentials (Clock, Calculator, Calendar, Recorder, Files, Notes)
        takeFolder(id = "folder_daily", name = "Daily Use", orderIndex = 10) { app ->
            val pkg = app.packageName.lowercase()
            val lbl = app.label.lowercase()
            listOf("clock", "deskclock", "alarm", "calculator", "calendar", "recorder", "soundrecorder", "compass", "files", "notes")
                .any { it in pkg || it in lbl }
        }

        // 3. Games Folder (only created when 2+ games are installed)
        takeFolder(id = "folder_games", name = "Games", orderIndex = 14) { app ->
            val pkg = app.packageName.lowercase()
            val lbl = app.label.lowercase()
            listOf("game", "roblox", "minecraft", "pubg", "chess", "puzzle", "clash", "brawl", "candy", "arcade")
                .any { it in pkg || it in lbl }
        }

        return folders
    }

    fun rebuildHomeFolders() {
        val apps = _uiState.value.allApps
        viewModelScope.launch {
            prefsRepo.updateConfig { it.copy(autoGroupHomeFolders = true) }
            syncHomeAppsAndFolders(apps, forceRebuildFolders = true)
            showBanner("Essential folders created; remaining apps scattered on Home")
        }
    }

    fun scatterAllAppsOnHome() {
        val apps = _uiState.value.allApps
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val dockSet = cfg.dockPackages.toSet()
                val visiblePkgs = apps
                    .filter { it.packageName !in cfg.hiddenPackages && it.packageName !in dockSet }
                    .map { it.packageName }
                cfg.copy(
                    autoGroupHomeFolders = false,
                    homeFolders = emptyList(),
                    pinnedHomePackages = visiblePkgs
                )
            }
            _uiState.update { it.copy(expandedFolder = null) }
            showBanner("All apps scattered across Home pages")
        }
    }

    fun openCreateFolderDialog() {
        _uiState.update {
            it.copy(
                showCreateFolderDialog = true,
                contextMenuApp = null,
                showControlCenter = false,
                showSpotlight = false
            )
        }
    }

    fun dismissCreateFolderDialog() {
        _uiState.update { it.copy(showCreateFolderDialog = false) }
    }

    fun createFolder(
        name: String,
        packages: List<String>,
        pageIndex: Int = 0,
        isLarge2x2: Boolean = false
    ) {
        val cleanName = name.trim().ifBlank { "Folder" }
        val cleanPkgs = packages.distinct().take(LockSecurityUtils.MAX_FOLDER_APPS)
        if (cleanPkgs.isEmpty()) return
        val pkgSet = cleanPkgs.toSet()
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val updatedExisting = cfg.homeFolders.mapNotNull { folder ->
                    val next = folder.packages.filterNot { it in pkgSet }
                    if (next.isEmpty()) null else folder.copy(packages = next)
                }
                val newFolder = HomeFolder(
                    name = cleanName,
                    packages = cleanPkgs,
                    isLarge2x2 = isLarge2x2,
                    pageIndex = pageIndex.coerceAtLeast(0),
                    orderIndex = (cfg.pinnedHomePackages.size.coerceAtMost(8))
                )
                cfg.copy(
                    homeFolders = updatedExisting + newFolder,
                    pinnedHomePackages = cfg.pinnedHomePackages.filterNot { it in pkgSet }
                )
            }
            _uiState.update { it.copy(showCreateFolderDialog = false) }
            showBanner("Created \"$cleanName\" folder")
        }
    }

    fun addAppToFolder(folderId: String, packageName: String) {
        viewModelScope.launch {
            var targetName = ""
            var folderFull = false
            prefsRepo.updateConfig { cfg ->
                val targetFolder = cfg.homeFolders.find { it.id == folderId } ?: return@updateConfig cfg
                if (packageName !in targetFolder.packages && targetFolder.packages.size >= LockSecurityUtils.MAX_FOLDER_APPS) {
                    folderFull = true
                    return@updateConfig cfg
                }
                val updatedFolders = cfg.homeFolders.mapNotNull { folder ->
                    when {
                        folder.id == folderId -> {
                            targetName = folder.name
                            val next = if (packageName in folder.packages) folder.packages else folder.packages + packageName
                            folder.copy(packages = next.take(LockSecurityUtils.MAX_FOLDER_APPS))
                        }
                        packageName in folder.packages -> {
                            val next = folder.packages - packageName
                            if (next.isEmpty()) null else folder.copy(packages = next)
                        }
                        else -> folder
                    }
                }
                cfg.copy(
                    homeFolders = updatedFolders,
                    pinnedHomePackages = cfg.pinnedHomePackages - packageName
                )
            }
            if (folderFull) {
                _uiState.update { it.copy(contextMenuApp = null) }
                showBanner("Folder limit is 18 apps (2 pages of 9)")
                return@launch
            }
            _uiState.update { state ->
                val active = state.expandedFolder
                val nextActive = if (active?.id == folderId && packageName !in active.packages) {
                    active.copy(packages = (active.packages + packageName).take(LockSecurityUtils.MAX_FOLDER_APPS))
                } else active
                state.copy(contextMenuApp = null, expandedFolder = nextActive)
            }
            if (targetName.isNotBlank()) showBanner("Added to $targetName")
        }
    }

    fun setFolderApps(folderId: String, packages: List<String>) {
        val cleanPkgs = packages.distinct().take(LockSecurityUtils.MAX_FOLDER_APPS)
        val pkgSet = cleanPkgs.toSet()
        viewModelScope.launch {
            var updatedExpanded: HomeFolder? = null
            prefsRepo.updateConfig { cfg ->
                val targetOld = cfg.homeFolders.find { it.id == folderId }
                val removedFromTarget = targetOld?.packages.orEmpty().filterNot { it in pkgSet }
                val updatedFolders = cfg.homeFolders.mapNotNull { folder ->
                    if (folder.id == folderId) {
                        if (cleanPkgs.isEmpty()) null
                        else folder.copy(packages = cleanPkgs).also { updatedExpanded = it }
                    } else {
                        val filtered = folder.packages.filterNot { it in pkgSet }
                        if (filtered.isEmpty()) null else folder.copy(packages = filtered)
                    }
                }
                val nextPinned = (cfg.pinnedHomePackages.filterNot { it in pkgSet } + removedFromTarget).distinct()
                cfg.copy(homeFolders = updatedFolders, pinnedHomePackages = nextPinned)
            }
            _uiState.update { state ->
                if (state.expandedFolder?.id == folderId) {
                    state.copy(expandedFolder = updatedExpanded)
                } else state
            }
        }
    }

    fun toggleFolderSize(folderId: String) {
        viewModelScope.launch {
            var updatedExpanded: HomeFolder? = null
            prefsRepo.updateConfig { cfg ->
                val updated = cfg.homeFolders.map { folder ->
                    if (folder.id == folderId) {
                        folder.copy(isLarge2x2 = !folder.isLarge2x2).also { updatedExpanded = it }
                    } else folder
                }
                cfg.copy(homeFolders = updated)
            }
            _uiState.update { state ->
                if (state.expandedFolder?.id == folderId) state.copy(expandedFolder = updatedExpanded) else state
            }
        }
    }

    fun moveFolderPosition(folderId: String, deltaOrder: Int, targetPage: Int? = null) {
        viewModelScope.launch {
            var updatedExpanded: HomeFolder? = null
            prefsRepo.updateConfig { cfg ->
                val updated = cfg.homeFolders.map { folder ->
                    if (folder.id == folderId) {
                        folder.copy(
                            orderIndex = (folder.orderIndex + deltaOrder).coerceIn(0, 40),
                            pageIndex = (targetPage ?: folder.pageIndex).coerceAtLeast(0)
                        ).also { updatedExpanded = it }
                    } else folder
                }
                val (cW, cH, cF) = HomeLayoutPacker.compactEmptyPagesForAll(
                    cfg.customWidgets,
                    cfg.hostedAppWidgets,
                    updated,
                    protectedPages = lastKnownAppPages + (targetPage ?: 0)
                )
                cfg.copy(customWidgets = cW, hostedAppWidgets = cH, homeFolders = cF)
            }
            _uiState.update { state ->
                if (state.expandedFolder?.id == folderId && updatedExpanded != null) {
                    state.copy(expandedFolder = updatedExpanded)
                } else state
            }
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val target = cfg.homeFolders.find { it.id == folderId } ?: return@updateConfig cfg
                val remainingFolders = cfg.homeFolders.filterNot { it.id == folderId }
                val nextPinned = (cfg.pinnedHomePackages + target.packages).distinct()
                val (cW, cH, cF) = HomeLayoutPacker.compactEmptyPagesForAll(
                    cfg.customWidgets,
                    cfg.hostedAppWidgets,
                    remainingFolders,
                    protectedPages = lastKnownAppPages
                )
                cfg.copy(
                    customWidgets = cW,
                    hostedAppWidgets = cH,
                    homeFolders = cF,
                    pinnedHomePackages = nextPinned
                )
            }
            _uiState.update { it.copy(expandedFolder = null, selectedEditItemKey = null) }
            showBanner("Folder ungrouped to Home screen")
        }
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
                    val telemetry = withContext(Dispatchers.IO) { appsRepo.readTelemetry(torchState) }
                    _uiState.update { it.copy(telemetry = telemetry) }
                }
                delay(15_000L)
            }
        }
    }

    fun refreshTelemetryNow() {
        viewModelScope.launch {
            runCatching {
                val torchState = _uiState.value.telemetry.torchEnabled
                val telemetry = withContext(Dispatchers.IO) { appsRepo.readTelemetry(torchState) }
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
                showAppDrawer = false,
                showControlCenter = false,
                showSpotlight = false,
                showCustomizationStudio = false,
                showHomeCustomizeSheet = false,
                requestedHomeSubPage = 999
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
        AetherLockCoordinator.armManualLock()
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
        AetherLockCoordinator.markUnlocked()
        _uiState.update { it.copy(showLockScreen = false) }
    }

    fun openLockNotification(item: LockScreenNotification) {
        val opened = SystemActivityMonitor.openNotification(getApplication(), item.key, item.packageName)
        if (opened) {
            AetherLockCoordinator.markUnlocked()
            _uiState.update { it.copy(showLockScreen = false) }
        } else {
            showBanner("Unable to open ${item.appName}")
        }
    }

    fun dismissLockNotification(key: String) {
        SystemActivityMonitor.dismissNotification(key)
    }

    fun clearAllLockNotifications() {
        SystemActivityMonitor.clearAllClearableNotifications()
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
                val nextFolders = cfg.homeFolders
                    .map { f ->
                        when {
                            f.pageIndex == pageIndex -> f.copy(pageIndex = (pageIndex - 1).coerceAtLeast(0))
                            f.pageIndex > pageIndex -> f.copy(pageIndex = f.pageIndex - 1)
                            else -> f
                        }
                    }
                val (compactedCustom, compactedHosted, compactedFolders) = HomeLayoutPacker.compactEmptyPagesForAll(
                    nextCustom,
                    nextHosted,
                    nextFolders,
                    protectedPages = lastKnownAppPages
                )
                cfg.copy(
                    customWidgets = compactedCustom,
                    hostedAppWidgets = compactedHosted,
                    homeFolders = compactedFolders,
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
        showBanner("Enable Aether notification access for song titles & notification badges")
    }

    fun setDefaultLockScreen(enabled: Boolean) {
        val ctx = getApplication<Application>()
        updateConfig { it.copy(defaultLockScreenEnabled = enabled) }
        AetherLockScreenService.sync(ctx, enabled)
        if (enabled && !SystemActivityMonitor.hasOverlayPermission(ctx)) {
            runCatching {
                ctx.startActivity(SystemActivityMonitor.buildOverlayPermissionIntent(ctx))
            }
            showBanner("Home lock active — grant \"Display over other apps\" to lock over all apps")
            return
        }
        showBanner(
            if (enabled) "Aether Default Lock Screen active (set Android lock to None for single lock)"
            else "Default Lock Screen paused"
        )
    }

    fun openSecurityLockSettings() {
        appsRepo.openSystemSettings(Settings.ACTION_SECURITY_SETTINGS)
    }

    fun setLockPasscode(pin: String, length: Int) {
        val targetLength = if (length == 6) 6 else 4
        if (!LockSecurityUtils.isValidPasscode(pin, targetLength)) {
            showBanner("Enter a $targetLength-digit passcode")
            return
        }
        val salt = LockSecurityUtils.generateSalt()
        val hash = LockSecurityUtils.hashPasscode(pin, salt)
        updateConfig {
            it.copy(
                lockPasscodeEnabled = true,
                lockPasscodeHash = hash,
                lockPasscodeSalt = salt,
                lockPasscodeLength = targetLength
            )
        }
        showBanner("$targetLength-digit Lock Screen passcode saved")
    }

    fun disableLockPasscode() {
        updateConfig {
            it.copy(
                lockPasscodeEnabled = false,
                lockPasscodeHash = "",
                lockPasscodeSalt = "",
                lockFingerprintEnabled = false
            )
        }
        showBanner("Lock Screen passcode removed")
    }

    fun setLockFingerprintEnabled(enabled: Boolean) {
        val ctx = getApplication<Application>()
        if (enabled && !LockSecurityUtils.canUseBiometrics(ctx)) {
            showBanner("No enrolled fingerprint found — enroll one in Android Security settings")
            return
        }
        updateConfig { it.copy(lockFingerprintEnabled = enabled) }
        showBanner(if (enabled) "Fingerprint unlock enabled" else "Fingerprint unlock disabled")
    }

    fun verifyLockPasscode(pin: String): Boolean {
        val cfg = _uiState.value.config
        if (!cfg.lockPasscodeEnabled) return true
        return LockSecurityUtils.verifyPasscode(pin, cfg.lockPasscodeSalt, cfg.lockPasscodeHash)
    }

    suspend fun persistWidgetImage(uri: Uri): String? =
        appsRepo.persistPickedImage(uri, "widget_img_${System.currentTimeMillis()}_", replaceExistingPrefix = false)

    fun saveCustomWidget(widget: CustomPhotoWidget) {
        viewModelScope.launch {
            val safePage = widget.pageIndex.coerceAtLeast(0)
            var isEdit = false
            prefsRepo.updateConfig { cfg ->
                val list = cfg.customWidgets.toMutableList()
                val idx = list.indexOfFirst { it.id == widget.id }
                isEdit = idx >= 0
                val normalized = widget.copy(
                    pageIndex = safePage,
                    orderIndex = widget.orderIndex.coerceAtLeast(0)
                )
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

    fun moveCustomWidget(widgetId: String, deltaOrder: Int, targetPage: Int? = null) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val nextWidgets = cfg.customWidgets.map { w ->
                    if (w.id == widgetId) {
                        w.copy(
                            orderIndex = (w.orderIndex + deltaOrder).coerceIn(0, 48),
                            pageIndex = (targetPage ?: w.pageIndex).coerceAtLeast(0)
                        )
                    } else w
                }
                val (cW, cH, cF) = HomeLayoutPacker.compactEmptyPagesForAll(
                    nextWidgets,
                    cfg.hostedAppWidgets,
                    cfg.homeFolders,
                    protectedPages = lastKnownAppPages + (targetPage ?: 0)
                )
                cfg.copy(customWidgets = cW, hostedAppWidgets = cH, homeFolders = cF)
            }
        }
    }

    fun moveHostedWidget(appWidgetId: Int, deltaOrder: Int, targetPage: Int? = null) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val nextHosted = cfg.hostedAppWidgets.map { h ->
                    if (h.appWidgetId == appWidgetId) {
                        h.copy(
                            orderIndex = (h.orderIndex + deltaOrder).coerceIn(0, 48),
                            pageIndex = (targetPage ?: h.pageIndex).coerceAtLeast(0)
                        )
                    } else h
                }
                val (cW, cH, cF) = HomeLayoutPacker.compactEmptyPagesForAll(
                    cfg.customWidgets,
                    nextHosted,
                    cfg.homeFolders,
                    protectedPages = lastKnownAppPages + (targetPage ?: 0)
                )
                cfg.copy(customWidgets = cW, hostedAppWidgets = cH, homeFolders = cF)
            }
        }
    }

    fun moveHomeApp(packageName: String, deltaOrder: Int) {
        viewModelScope.launch {
            prefsRepo.updateConfig { cfg ->
                val list = cfg.pinnedHomePackages.toMutableList()
                val idx = list.indexOf(packageName)
                if (idx < 0) return@updateConfig cfg
                val target = (idx + deltaOrder).coerceIn(0, list.lastIndex)
                if (target != idx) {
                    val item = list.removeAt(idx)
                    list.add(target, item)
                }
                cfg.copy(pinnedHomePackages = list)
            }
        }
    }

    fun selectEditItem(key: String?) {
        _uiState.update { it.copy(selectedEditItemKey = key) }
    }

    fun removeCustomWidget(widgetId: String) {
        viewModelScope.launch {
            var removedImagePath: String? = null
            var inUsePaths: Set<String> = emptySet()
            prefsRepo.updateConfig { cfg ->
                removedImagePath = cfg.customWidgets.find { it.id == widgetId }?.imagePath
                val remaining = cfg.customWidgets.filterNot { it.id == widgetId }
                inUsePaths = buildSet {
                    cfg.customWallpaperPath?.let(::add)
                    cfg.customWidgetPhotoPath?.let(::add)
                    remaining.mapNotNull { it.imagePath }.forEach(::add)
                }
                val (compactedCustom, compactedHosted, compactedFolders) = HomeLayoutPacker.compactEmptyPagesForAll(
                    remaining,
                    cfg.hostedAppWidgets,
                    cfg.homeFolders,
                    protectedPages = lastKnownAppPages
                )
                cfg.copy(
                    customWidgets = compactedCustom,
                    hostedAppWidgets = compactedHosted,
                    homeFolders = compactedFolders,
                    extraHomePages = 0
                )
            }
            appsRepo.deleteStoredFileIfUnused(removedImagePath, inUsePaths)
            _uiState.update {
                it.copy(
                    showAddWidgetDialog = false,
                    editingWidget = null,
                    transientBlankPageIndex = null,
                    selectedEditItemKey = if (it.selectedEditItemKey == "widget:$widgetId") null else it.selectedEditItemKey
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
                val (compactedCustom, compactedHosted, compactedFolders) = HomeLayoutPacker.compactEmptyPagesForAll(
                    cfg.customWidgets,
                    remaining,
                    cfg.homeFolders,
                    protectedPages = lastKnownAppPages
                )
                cfg.copy(
                    customWidgets = compactedCustom,
                    hostedAppWidgets = compactedHosted,
                    homeFolders = compactedFolders,
                    extraHomePages = 0
                )
            }
            _uiState.update {
                it.copy(
                    selectedEditItemKey = if (it.selectedEditItemKey == "hosted:$appWidgetId") null else it.selectedEditItemKey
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

    fun syncLockWallpaperToSystem(cfgOverride: LauncherConfig? = null, silent: Boolean = false) {
        val cfg = cfgOverride ?: _uiState.value.config
        val (resId, filePath) = resolveLockWallpaperSource(cfg)
        viewModelScope.launch {
            val ok = appsRepo.applyToSystemLockWallpaper(resId, filePath)
            if (!silent) {
                showBanner(if (ok) "Lock screen applied to phone (FLAG_LOCK)" else "Unable to update phone lock screen")
            }
        }
    }

    private fun resolveLockWallpaperSource(cfg: LauncherConfig): Pair<Int?, String?> {
        return when (cfg.lockWallpaperPreset) {
            LockWallpaperPreset.CREATION_HANDS -> R.drawable.img_lock_creation_hands to null
            LockWallpaperPreset.ANGEL_ASCENSION -> R.drawable.img_lock_angel_ascension to null
            LockWallpaperPreset.MATCH_HOME -> {
                if (cfg.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO) {
                    null to cfg.customWallpaperPath
                } else {
                    val homeRes = when (cfg.wallpaperPreset) {
                        WallpaperPreset.SEPIA_RENAISSANCE -> R.drawable.img_wallpaper_sepia_renaissance
                        WallpaperPreset.CRIMSON_VELVET -> R.drawable.img_wallpaper_crimson_velvet
                        WallpaperPreset.OCHRE_FRESCO -> R.drawable.img_wallpaper_ochre_fresco
                        WallpaperPreset.AURORA_GLASS -> R.drawable.img_wallpaper_aurora_glass
                        WallpaperPreset.OBSIDIAN_PRISM -> R.drawable.img_wallpaper_obsidian_prism
                        WallpaperPreset.SOLAR_SILK -> R.drawable.img_wallpaper_solar_silk
                        WallpaperPreset.CUSTOM_PHOTO -> R.drawable.img_lock_creation_hands
                    }
                    homeRes to null
                }
            }
            LockWallpaperPreset.AURORA_GLASS -> R.drawable.img_wallpaper_aurora_glass to null
            LockWallpaperPreset.OBSIDIAN_PRISM -> R.drawable.img_wallpaper_obsidian_prism to null
            LockWallpaperPreset.SEPIA_RENAISSANCE -> R.drawable.img_wallpaper_sepia_renaissance to null
            LockWallpaperPreset.CRIMSON_VELVET -> R.drawable.img_wallpaper_crimson_velvet to null
            LockWallpaperPreset.OCHRE_FRESCO -> R.drawable.img_wallpaper_ochre_fresco to null
            LockWallpaperPreset.CUSTOM_PHOTO -> {
                if (!cfg.customLockWallpaperPath.isNullOrBlank()) null to cfg.customLockWallpaperPath
                else R.drawable.img_lock_creation_hands to null
            }
        }
    }

    fun onCustomLockWallpaperPicked(uri: Uri) {
        viewModelScope.launch {
            val savedPath = appsRepo.persistPickedLockWallpaper(uri)
            if (savedPath != null) {
                prefsRepo.updateConfig {
                    it.copy(
                        lockWallpaperPreset = LockWallpaperPreset.CUSTOM_PHOTO,
                        customLockWallpaperPath = savedPath
                    )
                }
                appsRepo.applyToSystemLockWallpaper(null, savedPath)
                showBanner("Lock screen photo updated")
            } else {
                showBanner("Could not load selected image")
            }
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
                showCreateFolderDialog = false,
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
                selectedEditItemKey = if (!enabled) null else it.selectedEditItemKey,
                showHomeCustomizeSheet = if (!enabled) false else it.showHomeCustomizeSheet,
                transientBlankPageIndex = if (!enabled) null else it.transientBlankPageIndex
            )
        }
        if (!enabled) {
            viewModelScope.launch {
                prefsRepo.updateConfig { cfg ->
                    val (compactedCustom, compactedHosted, compactedFolders) = HomeLayoutPacker.compactEmptyPagesForAll(
                        cfg.customWidgets,
                        cfg.hostedAppWidgets,
                        cfg.homeFolders,
                        protectedPages = lastKnownAppPages
                    )
                    cfg.copy(
                        customWidgets = compactedCustom,
                        hostedAppWidgets = compactedHosted,
                        homeFolders = compactedFolders,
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
