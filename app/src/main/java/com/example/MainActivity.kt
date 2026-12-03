package com.example

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.HostedAppWidget
import com.example.model.StudioTab
import com.example.model.WidgetSizeSpan
import com.example.service.AetherLockCoordinator
import com.example.service.AetherLockScreenService
import com.example.ui.components.AssistiveTouchOrb
import com.example.ui.components.LocalAetherVisualConfig
import com.example.ui.screens.AddCustomWidgetDialog
import com.example.ui.screens.AppContextMenuDialog
import com.example.ui.screens.ControlCenterOverlay
import com.example.ui.screens.CreateFolderDialog
import com.example.ui.screens.CustomizationStudioSheet
import com.example.ui.screens.FolderOverlayDialog
import com.example.ui.screens.HomeCustomizeSheet
import com.example.ui.screens.HomeWorkspaceScreen
import com.example.ui.screens.IosLockScreenOverlay
import com.example.ui.screens.RenameAppDialog
import com.example.ui.screens.SpotlightSearchOverlay
import com.example.ui.theme.AetherTheme
import com.example.ui.theme.ObsidianBase
import com.example.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private val appWidgetHost: AppWidgetHost by lazy { AppWidgetHost(this, 2609) }
    private var screenStateReceiver: BroadcastReceiver? = null

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
        syncLockOverlayState()
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost.stopListening() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawableResource(android.R.color.black)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        registerMainScreenReceiver()
        if (savedInstanceState == null) {
            handleLaunchIntent(intent)
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var totalHomePages by remember { mutableIntStateOf(1) }
            var pendingWidgetPage by remember { mutableIntStateOf(0) }
            var pendingWidgetSpan by remember { mutableStateOf(WidgetSizeSpan.WIDE_2X1) }
            var pendingFolderSeedPkg by remember { mutableStateOf<String?>(null) }

            fun commitHostedWidget(appWidgetId: Int) {
                val info = runCatching {
                    AppWidgetManager.getInstance(this@MainActivity).getAppWidgetInfo(appWidgetId)
                }.getOrNull()
                val pkg = info?.provider?.packageName.orEmpty()
                val label = runCatching { info?.loadLabel(packageManager) }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: "App Widget"
                viewModel.addHostedAppWidget(
                    HostedAppWidget(
                        appWidgetId = appWidgetId,
                        providerPackage = pkg,
                        label = label,
                        sizeSpan = pendingWidgetSpan,
                        pageIndex = pendingWidgetPage
                    )
                )
            }

            val configureWidgetLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val widgetId = result.data?.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
                if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    commitHostedWidget(widgetId)
                } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
                }
            }

            val pickWidgetLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val widgetId = result.data?.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
                if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val info = runCatching {
                        AppWidgetManager.getInstance(this@MainActivity).getAppWidgetInfo(widgetId)
                    }.getOrNull()
                    val configure = info?.configure
                    if (configure != null) {
                        val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                            component = configure
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        }
                        runCatching { configureWidgetLauncher.launch(cfgIntent) }
                            .onFailure { commitHostedWidget(widgetId) }
                    } else {
                        commitHostedWidget(widgetId)
                    }
                } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
                }
            }

            val launchSystemWidgetPicker: (Int, WidgetSizeSpan) -> Unit = { targetPage, span ->
                pendingWidgetPage = targetPage.coerceAtLeast(0)
                pendingWidgetSpan = span
                runCatching {
                    val id = appWidgetHost.allocateAppWidgetId()
                    val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    }
                    pickWidgetLauncher.launch(pickIntent)
                }.onFailure {
                    viewModel.showBanner("Android widget picker unavailable on this device")
                }
            }

            val rolePromptLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                viewModel.refreshDefaultLauncherStatus()
                if (viewModel.uiState.value.isDefaultLauncher) {
                    viewModel.showBanner("Aether is now your Default Home")
                }
            }

            val requestDefaultLauncher: () -> Unit = {
                val roleIntent = viewModel.getRequestDefaultLauncherIntent()
                if (roleIntent != null) {
                    runCatching { rolePromptLauncher.launch(roleIntent) }
                        .onFailure { viewModel.openDefaultLauncherSettings() }
                } else {
                    viewModel.openDefaultLauncherSettings()
                }
            }

            LaunchedEffect(uiState.config.screenBrightness) {
                runCatching {
                    val attrs = window.attributes
                    attrs.screenBrightness = if (uiState.config.screenBrightness < 0f) {
                        WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    } else {
                        uiState.config.screenBrightness.coerceIn(0.05f, 1f)
                    }
                    window.attributes = attrs
                }
            }

            val hasActiveOverlay = uiState.showLockScreen ||
                uiState.showControlCenter ||
                uiState.showSpotlight ||
                uiState.showCustomizationStudio ||
                uiState.showHomeCustomizeSheet ||
                uiState.showAddWidgetDialog ||
                uiState.showCreateFolderDialog ||
                uiState.expandedFolder != null ||
                uiState.contextMenuApp != null ||
                uiState.renameTargetApp != null ||
                uiState.isHomeEditMode

            val extraBlurDp = 0.dp
            val cachedMathResult = remember(uiState.searchQuery) {
                viewModel.evaluateQuickMath(uiState.searchQuery)
            }

            BackHandler(enabled = hasActiveOverlay) {
                when {
                    uiState.showLockScreen -> Unit
                    uiState.renameTargetApp != null -> viewModel.dismissRenameDialog()
                    uiState.contextMenuApp != null -> viewModel.dismissContextMenu()
                    uiState.showCreateFolderDialog -> {
                        pendingFolderSeedPkg = null
                        viewModel.dismissCreateFolderDialog()
                    }
                    uiState.expandedFolder != null -> viewModel.dismissFolder()
                    uiState.showAddWidgetDialog -> viewModel.dismissAddWidgetDialog()
                    uiState.showHomeCustomizeSheet -> viewModel.dismissHomeCustomizeSheet()
                    uiState.isHomeEditMode -> viewModel.setHomeEditMode(false)
                    else -> viewModel.dismissAllOverlays()
                }
            }

            AetherTheme(
                accentTheme = uiState.config.accentTheme,
                customAccentColor = uiState.config.customAccentColor,
                focusMode = uiState.config.activeFocusMode,
                autoMatchWallpaperColors = uiState.config.autoMatchWallpaperColors,
                extractedPrimaryColor = uiState.config.extractedPrimaryColor,
                extractedSecondaryColor = uiState.config.extractedSecondaryColor
            ) {
                CompositionLocalProvider(LocalAetherVisualConfig provides uiState.config) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianBase)
                    ) {
                        HomeWorkspaceScreen(
                            uiState = uiState,
                            appWidgetHost = appWidgetHost,
                            extraBlurDp = extraBlurDp,
                            onLaunchApp = viewModel::launchApp,
                            onLongPressApp = viewModel::showContextMenu,
                            onUnpinHomeApp = viewModel::togglePinToHome,
                            onOpenFolder = viewModel::openFolder,
                            onToggleTimer = viewModel::toggleFocusTimer,
                            onResetTimer = viewModel::resetFocusTimer,
                            onToggleMedia = viewModel::toggleMediaPlay,
                            onSkipMedia = viewModel::skipTrack,
                            onPreviousMedia = viewModel::previousTrack,
                            onOpenSearch = viewModel::openSpotlight,
                            onOpenControlCenter = viewModel::openControlCenter,
                            onOpenStudio = viewModel::openCustomizationStudio,
                            onOpenHomeCustomize = viewModel::openHomeCustomizeSheet,
                            onOpenAddWidget = { existing, pageIdx ->
                                viewModel.openAddWidgetDialog(existing, pageIdx)
                            },
                            onOpenCreateFolder = {
                                pendingFolderSeedPkg = null
                                viewModel.openCreateFolderDialog()
                            },
                            onCreateNewHomePage = { openWidget, count ->
                                viewModel.createNewHomePage(openWidget, count)
                            },
                            onDeleteHomePage = viewModel::deleteHomePage,
                            onConsumeRequestedHomeSubPage = viewModel::consumeRequestedHomeSubPage,
                            onHomePagesCountChanged = { totalHomePages = it },
                            onOccupiedAppPagesChanged = viewModel::updateOccupiedAppPages,
                            onUpdateWidgetInline = viewModel::updateWidgetInline,
                            onRemoveCustomWidget = viewModel::removeCustomWidget,
                            onRemoveHostedWidget = { id ->
                                runCatching { appWidgetHost.deleteAppWidgetId(id) }
                                viewModel.removeHostedAppWidget(id)
                            },
                            onMoveCustomWidget = { id, delta -> viewModel.moveCustomWidget(id, delta, null) },
                            onMoveHostedWidget = { id, delta -> viewModel.moveHostedWidget(id, delta, null) },
                            onMoveFolder = { id, delta -> viewModel.moveFolderPosition(id, delta, null) },
                            onDeleteFolder = viewModel::deleteFolder,
                            onMoveHomeApp = viewModel::moveHomeApp,
                            onSelectEditItem = viewModel::selectEditItem,
                            onTriggerDoubleTap = {
                                viewModel.triggerGestureAction(uiState.config.doubleTapAction)
                            },
                            onTriggerSwipeDown = {
                                viewModel.triggerGestureAction(uiState.config.swipeDownAction)
                            },
                            onToggleHomeEditMode = viewModel::setHomeEditMode,
                            onUpdateQuickNote = viewModel::updateQuickNote,
                            onCycleArtwork = viewModel::cycleCuratedArtwork,
                            onUpdateDailyQuote = viewModel::updateDailyQuote,
                            onOpenCamera = viewModel::openCamera,
                            onOpenSystemSettings = viewModel::openSystemSettings,
                            onRequestDefaultLauncher = requestDefaultLauncher,
                            onDismissDefaultLauncherPrompt = viewModel::dismissDefaultLauncherPrompt,
                            mathResult = cachedMathResult,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onWebSearch = viewModel::searchWeb,
                            onMapsSearch = viewModel::searchMaps,
                            onDialNumber = viewModel::dialNumber,
                            onClearRecentSearches = viewModel::clearRecentSearches
                        )

                        AnimatedVisibility(
                            visible = uiState.showControlCenter,
                            enter = slideInVertically(
                                initialOffsetY = { -it / 4 },
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(tween(150)),
                            exit = slideOutVertically(
                                targetOffsetY = { -it / 4 },
                                animationSpec = tween(140)
                            ) + fadeOut(tween(130))
                        ) {
                            ControlCenterOverlay(
                                uiState = uiState,
                                onToggleTorch = viewModel::toggleTorch,
                                onVolumeChange = viewModel::setMediaVolume,
                                onBrightnessChange = viewModel::setWindowBrightness,
                                onResetBrightness = viewModel::resetWindowBrightnessToSystem,
                                onSelectFocusMode = viewModel::setFocusMode,
                                onCycleFocusMode = viewModel::cycleFocusMode,
                                onToggleMediaPlay = viewModel::toggleMediaPlay,
                                onSkipNext = viewModel::skipTrack,
                                onSkipPrevious = viewModel::previousTrack,
                                onGlassIntensityChange = { intensity ->
                                    viewModel.updateConfig { it.copy(glassIntensity = intensity) }
                                },
                                onOpenCamera = viewModel::openCamera,
                                onOpenSystemSettings = viewModel::openSystemSettings,
                                onOpenDefaultLauncher = requestDefaultLauncher,
                                onOpenStudio = { tab -> viewModel.openCustomizationStudio(tab) },
                                onOpenLockScreen = viewModel::openLockScreen,
                                onDismiss = viewModel::dismissAllOverlays
                            )
                        }

                        AnimatedVisibility(
                            visible = uiState.showSpotlight,
                            enter = fadeIn(tween(150)) + slideInVertically(
                                initialOffsetY = { -it / 6 },
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                            ),
                            exit = fadeOut(tween(120)) + slideOutVertically(
                                targetOffsetY = { -it / 6 },
                                animationSpec = tween(120)
                            )
                        ) {
                            SpotlightSearchOverlay(
                                uiState = uiState,
                                mathResult = cachedMathResult,
                                onQueryChange = viewModel::updateSearchQuery,
                                onLaunchApp = viewModel::launchApp,
                                onLongPressApp = viewModel::showContextMenu,
                                onOpenStudio = viewModel::openCustomizationStudio,
                                onOpenAddWidget = { viewModel.openAddWidgetDialog(null) },
                                onApplyThemePack = { pack ->
                                    viewModel.applyAestheticThemePack(pack)
                                    viewModel.dismissAllOverlays()
                                },
                                onOpenControlCenter = viewModel::openControlCenter,
                                onToggleTorch = viewModel::toggleTorch,
                                onOpenDefaultLauncher = requestDefaultLauncher,
                                onOpenSystemSettings = viewModel::openSystemSettings,
                                onWebSearch = viewModel::searchWeb,
                                onMapsSearch = viewModel::searchMaps,
                                onDialNumber = viewModel::dialNumber,
                                onClearRecentSearches = viewModel::clearRecentSearches,
                                onDismiss = viewModel::dismissAllOverlays
                            )
                        }

                        AnimatedVisibility(
                            visible = uiState.showCustomizationStudio,
                            enter = slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(tween(150)),
                            exit = slideOutVertically(
                                targetOffsetY = { it / 4 },
                                animationSpec = tween(140)
                            ) + fadeOut(tween(130))
                        ) {
                            CustomizationStudioSheet(
                                uiState = uiState,
                                onSelectTab = viewModel::selectStudioTab,
                                onApplyThemePack = viewModel::applyAestheticThemePack,
                                onApplyPreset = viewModel::applyBlendPreset,
                                onUpdateConfig = viewModel::updateConfig,
                                onCustomWallpaperPicked = viewModel::onCustomWallpaperPicked,
                                onCustomWidgetPhotoPicked = viewModel::onCustomWidgetPhotoPicked,
                                onOpenAddWidget = { existing -> viewModel.openAddWidgetDialog(existing, 0) },
                                onCreateNewWidgetPage = {
                                    viewModel.createNewHomePage(openAddWidgetAfter = true, currentTotalHomePages = totalHomePages)
                                },
                                onRemoveCustomWidget = viewModel::removeCustomWidget,
                                onRemoveHostedWidget = { id ->
                                    runCatching { appWidgetHost.deleteAppWidgetId(id) }
                                    viewModel.removeHostedAppWidget(id)
                                },
                                onSetAlwaysOnOverlay = viewModel::setAlwaysOnOverlay,
                                onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                                onSyncSystemWallpaper = viewModel::syncCurrentWallpaperToSystem,
                                onSyncLockWallpaper = { viewModel.syncLockWallpaperToSystem(silent = false) },
                                onCustomLockPhotoPicked = viewModel::onCustomLockWallpaperPicked,
                                onRebuildFolders = viewModel::rebuildHomeFolders,
                                onScatterAllApps = viewModel::scatterAllAppsOnHome,
                                onUnhideApp = viewModel::toggleHideApp,
                                onOpenLockScreen = viewModel::openLockScreen,
                                onSetDefaultLockScreen = viewModel::setDefaultLockScreen,
                                onOpenSecuritySettings = viewModel::openSecurityLockSettings,
                                onSetLockPasscode = viewModel::setLockPasscode,
                                onDisableLockPasscode = viewModel::disableLockPasscode,
                                onSetLockFingerprint = viewModel::setLockFingerprintEnabled,
                                onOpenDefaultLauncher = requestDefaultLauncher,
                                onDismiss = viewModel::dismissAllOverlays
                            )
                        }

                        AnimatedVisibility(
                            visible = uiState.expandedFolder != null,
                            enter = fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.90f,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
                            ),
                            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f)
                        ) {
                            uiState.expandedFolder?.let { folder ->
                                FolderOverlayDialog(
                                    folder = folder,
                                    uiState = uiState,
                                    totalHomePages = totalHomePages,
                                    onLaunchApp = viewModel::launchApp,
                                    onLongPressApp = viewModel::showContextMenu,
                                    onRenameFolder = viewModel::renameFolder,
                                    onRemoveAppFromFolder = viewModel::removeAppFromFolder,
                                    onSetFolderApps = viewModel::setFolderApps,
                                    onToggleFolderSize = viewModel::toggleFolderSize,
                                    onMoveFolder = viewModel::moveFolderPosition,
                                    onDeleteFolder = viewModel::deleteFolder,
                                    onDismiss = viewModel::dismissFolder
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = uiState.showCreateFolderDialog,
                            enter = fadeIn(tween(140)) + scaleIn(
                                initialScale = 0.94f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                            ),
                            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.94f)
                        ) {
                            CreateFolderDialog(
                                uiState = uiState,
                                totalHomePages = totalHomePages,
                                initialSelectedPackages = listOfNotNull(pendingFolderSeedPkg),
                                onCreateFolder = { name, packages, pageIndex, isLarge ->
                                    pendingFolderSeedPkg = null
                                    viewModel.createFolder(name, packages, pageIndex, isLarge)
                                },
                                onDismiss = {
                                    pendingFolderSeedPkg = null
                                    viewModel.dismissCreateFolderDialog()
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = uiState.showHomeCustomizeSheet,
                            enter = slideInVertically(
                                initialOffsetY = { it / 3 },
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(tween(150)),
                            exit = slideOutVertically(
                                targetOffsetY = { it / 3 },
                                animationSpec = tween(130)
                            ) + fadeOut(tween(120))
                        ) {
                            HomeCustomizeSheet(
                                config = uiState.config,
                                hasNotificationAccess = uiState.liveActivity.hasNotificationAccess,
                                onUpdateConfig = viewModel::updateConfig,
                                onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                                onScatterAllApps = viewModel::scatterAllAppsOnHome,
                                onOpenFullStudio = {
                                    viewModel.dismissHomeCustomizeSheet()
                                    viewModel.openCustomizationStudio(StudioTab.ICONS_GRID)
                                },
                                onDismiss = viewModel::dismissHomeCustomizeSheet
                            )
                        }

                        AnimatedVisibility(
                            visible = uiState.showAddWidgetDialog,
                            enter = fadeIn(tween(140)) + scaleIn(
                                initialScale = 0.94f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                            ),
                            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.94f)
                        ) {
                            AddCustomWidgetDialog(
                                config = uiState.config,
                                telemetry = uiState.telemetry,
                                existingWidget = uiState.editingWidget,
                                defaultPageIndex = uiState.pendingWidgetPageIndex,
                                totalHomePages = totalHomePages,
                                onPersistWidgetImage = viewModel::persistWidgetImage,
                                onPickSystemWidget = launchSystemWidgetPicker,
                                onSaveWidget = viewModel::saveCustomWidget,
                                onDeleteWidget = viewModel::removeCustomWidget,
                                onDismiss = viewModel::dismissAddWidgetDialog
                            )
                        }

                        // iOS AssistiveTouch Floating Orb (accessible across Home & App Library)
                        if (uiState.config.assistiveTouchEnabled &&
                            !uiState.showLockScreen &&
                            !uiState.showControlCenter &&
                            !uiState.showCustomizationStudio &&
                            !uiState.showHomeCustomizeSheet &&
                            !uiState.showAddWidgetDialog &&
                            !uiState.showCreateFolderDialog
                        ) {
                            AssistiveTouchOrb(
                                config = uiState.config,
                                onOpenControlCenter = viewModel::openControlCenter,
                                onGoHome = {
                                    viewModel.dismissAllOverlays()
                                    viewModel.setHomeEditMode(false)
                                },
                                onCreateWidgetPage = {
                                    viewModel.createNewHomePage(openAddWidgetAfter = true, currentTotalHomePages = totalHomePages)
                                },
                                onOpenSmartSearch = viewModel::openSpotlight,
                                onOpenLockScreen = viewModel::openLockScreen,
                                onOpenStudio = { viewModel.openCustomizationStudio(StudioTab.PRESETS) }
                            )
                        }

                        AnimatedVisibility(
                            visible = uiState.showLockScreen,
                            enter = fadeIn(tween(120)),
                            exit = slideOutVertically(
                                targetOffsetY = { -it },
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                            ) + fadeOut(tween(150))
                        ) {
                            IosLockScreenOverlay(
                                uiState = uiState,
                                onUnlock = viewModel::unlockScreen,
                                onVerifyPasscode = viewModel::verifyLockPasscode,
                                onToggleTorch = viewModel::toggleTorch,
                                onOpenCamera = viewModel::openCamera,
                                onUpdateConfig = viewModel::updateConfig,
                                onCustomLockPhotoPicked = viewModel::onCustomLockWallpaperPicked,
                                onSyncLockToSystem = { viewModel.syncLockWallpaperToSystem(silent = false) },
                                onOpenNotification = viewModel::openLockNotification,
                                onDismissNotification = viewModel::dismissLockNotification,
                                onClearAllNotifications = viewModel::clearAllLockNotifications,
                                onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                                onToggleMediaPlay = viewModel::toggleMediaPlay,
                                onSkipMedia = viewModel::skipTrack,
                                onPreviousMedia = viewModel::previousTrack,
                                onOpenMediaSourceApp = { pkg ->
                                    uiState.allApps.find { it.packageName == pkg }?.let { app ->
                                        viewModel.launchApp(app)
                                        viewModel.unlockScreen()
                                    }
                                }
                            )
                        }

                        uiState.contextMenuApp?.let { app ->
                            val containingFolder = uiState.config.homeFolders.find { app.packageName in it.packages }
                            AppContextMenuDialog(
                                app = app,
                                iconBitmap = uiState.appIcons[app.packageName],
                                config = uiState.config,
                                folders = uiState.config.homeFolders,
                                containingFolder = containingFolder,
                                onTogglePinHome = { viewModel.togglePinToHome(app) },
                                onToggleDock = { viewModel.toggleDockApp(app) },
                                onAddToFolder = { folderId -> viewModel.addAppToFolder(folderId, app.packageName) },
                                onCreateFolderWithApp = {
                                    pendingFolderSeedPkg = app.packageName
                                    viewModel.openCreateFolderDialog()
                                },
                                onRemoveFromFolder = { folderId ->
                                    viewModel.removeAppFromFolder(folderId, app.packageName)
                                    viewModel.dismissContextMenu()
                                },
                                onRename = { viewModel.openRenameDialog(app) },
                                onHide = { viewModel.toggleHideApp(app) },
                                onAppInfo = { viewModel.openAppInfo(app) },
                                onDismiss = viewModel::dismissContextMenu
                            )
                        }

                        uiState.renameTargetApp?.let { app ->
                            RenameAppDialog(
                                app = app,
                                onSave = { newLabel -> viewModel.renameApp(app, newLabel) },
                                onDismiss = viewModel::dismissRenameDialog
                            )
                        }

                        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                        AnimatedVisibility(
                            visible = uiState.statusBannerMessage != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = statusTop + 56.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xEE111827),
                                tonalElevation = 6.dp
                            ) {
                                Text(
                                    text = uiState.statusBannerMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        when {
            intent.action == "com.example.aether.OPEN_CONTROL_CENTER" -> {
                viewModel.openControlCenter()
            }
            intent.hasCategory(Intent.CATEGORY_HOME) -> {
                viewModel.dismissAllOverlays()
                viewModel.setHomeEditMode(false)
                if (AetherLockCoordinator.shouldShowOverlayInMainActivity() &&
                    viewModel.uiState.value.config.defaultLockScreenEnabled
                ) {
                    viewModel.openLockScreen()
                }
            }
            intent.hasCategory(Intent.CATEGORY_LAUNCHER) -> {
                viewModel.openCustomizationStudio(StudioTab.PRESETS)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        syncLockOverlayState()
        viewModel.refreshAppsIfStale()
        viewModel.refreshDefaultLauncherStatus()
        viewModel.refreshTelemetryNow()
        viewModel.refreshLiveActivityNow()
    }

    override fun onDestroy() {
        unregisterMainScreenReceiver()
        super.onDestroy()
    }

    private fun syncLockOverlayState() {
        val lockEnabled = viewModel.uiState.value.config.defaultLockScreenEnabled
        AetherLockCoordinator.isLockEnabled = lockEnabled
        if (AetherLockCoordinator.shouldShowOverlayInMainActivity() && lockEnabled) {
            if (!viewModel.uiState.value.showLockScreen) {
                viewModel.openLockScreen()
            }
        } else if (!AetherLockCoordinator.isLockPending && viewModel.uiState.value.showLockScreen) {
            viewModel.unlockScreen()
        }
    }

    private fun registerMainScreenReceiver() {
        if (screenStateReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                val lockEnabled = viewModel.uiState.value.config.defaultLockScreenEnabled
                AetherLockCoordinator.isLockEnabled = lockEnabled
                if (!lockEnabled) return
                when (action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        AetherLockCoordinator.onScreenOff()
                        viewModel.openLockScreen()
                    }
                    Intent.ACTION_SCREEN_ON,
                    Intent.ACTION_USER_PRESENT -> {
                        val pm = getSystemService(POWER_SERVICE) as? PowerManager
                        if (action == Intent.ACTION_SCREEN_ON && pm?.isInteractive == false) return
                        if (AetherLockCoordinator.shouldShowOverlayInMainActivity()) {
                            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                                viewModel.openLockScreen()
                            } else {
                                AetherLockScreenService.launchLockScreenActivity(this@MainActivity)
                            }
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            priority = IntentFilter.SYSTEM_HIGH_PRIORITY
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
        screenStateReceiver = receiver
    }

    private fun unregisterMainScreenReceiver() {
        val receiver = screenStateReceiver ?: return
        runCatching { unregisterReceiver(receiver) }
        screenStateReceiver = null
    }
}
