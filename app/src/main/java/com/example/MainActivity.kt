package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.StudioTab
import com.example.ui.components.AssistiveTouchOrb
import com.example.ui.components.LocalAetherVisualConfig
import com.example.ui.screens.AddCustomWidgetDialog
import com.example.ui.screens.AppContextMenuDialog
import com.example.ui.screens.AppDrawerSheet
import com.example.ui.screens.ControlCenterOverlay
import com.example.ui.screens.CustomizationStudioSheet
import com.example.ui.screens.FolderOverlayDialog
import com.example.ui.screens.HomeWorkspaceScreen
import com.example.ui.screens.IosLockScreenOverlay
import com.example.ui.screens.RenameAppDialog
import com.example.ui.screens.SpotlightSearchOverlay
import com.example.ui.theme.AetherTheme
import com.example.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        if (savedInstanceState == null) {
            handleLaunchIntent(intent)
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var totalHomePages by remember { mutableIntStateOf(1) }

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
                uiState.showAppDrawer ||
                uiState.showControlCenter ||
                uiState.showSpotlight ||
                uiState.showCustomizationStudio ||
                uiState.showAddWidgetDialog ||
                uiState.expandedFolder != null ||
                uiState.isIslandExpanded ||
                uiState.contextMenuApp != null ||
                uiState.renameTargetApp != null ||
                uiState.isHomeEditMode

            val targetBlur = if (
                uiState.config.blurEnabled && (
                    uiState.showAppDrawer ||
                        uiState.showControlCenter ||
                        uiState.showSpotlight ||
                        uiState.showCustomizationStudio ||
                        uiState.showAddWidgetDialog ||
                        uiState.expandedFolder != null
                    )
            ) 14.dp else 0.dp

            val extraBlurDp by animateDpAsState(
                targetValue = targetBlur,
                animationSpec = tween(durationMillis = if (uiState.config.animationsEnabled) 260 else 0),
                label = "overlay_backdrop_blur"
            )

            BackHandler(enabled = hasActiveOverlay) {
                when {
                    uiState.showLockScreen -> viewModel.unlockScreen()
                    uiState.renameTargetApp != null -> viewModel.dismissRenameDialog()
                    uiState.contextMenuApp != null -> viewModel.dismissContextMenu()
                    uiState.expandedFolder != null -> viewModel.dismissFolder()
                    uiState.showAddWidgetDialog -> viewModel.dismissAddWidgetDialog()
                    uiState.isIslandExpanded -> viewModel.collapseIsland()
                    uiState.isHomeEditMode -> viewModel.setHomeEditMode(false)
                    else -> viewModel.dismissAllOverlays()
                }
            }

            AetherTheme(
                accentTheme = uiState.config.accentTheme,
                focusMode = uiState.config.activeFocusMode,
                autoMatchWallpaperColors = uiState.config.autoMatchWallpaperColors,
                extractedPrimaryColor = uiState.config.extractedPrimaryColor,
                extractedSecondaryColor = uiState.config.extractedSecondaryColor
            ) {
                CompositionLocalProvider(LocalAetherVisualConfig provides uiState.config) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        HomeWorkspaceScreen(
                            uiState = uiState,
                            extraBlurDp = extraBlurDp,
                            onLaunchApp = viewModel::launchApp,
                            onLongPressApp = viewModel::showContextMenu,
                            onUnpinHomeApp = viewModel::togglePinToHome,
                            onOpenFolder = viewModel::openFolder,
                            onToggleIsland = viewModel::toggleIslandExpanded,
                            onSelectFocus = viewModel::setFocusMode,
                            onToggleTimer = viewModel::toggleFocusTimer,
                            onResetTimer = viewModel::resetFocusTimer,
                            onToggleMedia = viewModel::toggleMediaPlay,
                            onSkipMedia = viewModel::skipTrack,
                            onPreviousMedia = viewModel::previousTrack,
                            onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                            onOpenDrawer = {
                                viewModel.selectDrawerCategory(null)
                                viewModel.openAppDrawer()
                            },
                            onOpenDrawerCategory = { category ->
                                viewModel.selectDrawerCategory(category)
                                viewModel.openAppDrawer()
                            },
                            onOpenControlCenter = viewModel::openControlCenter,
                            onOpenStudio = viewModel::openCustomizationStudio,
                            onOpenAddWidget = { existing, pageIdx ->
                                viewModel.openAddWidgetDialog(existing, pageIdx)
                            },
                            onCreateNewHomePage = { openWidget, count ->
                                viewModel.createNewHomePage(openWidget, count)
                            },
                            onConsumeRequestedHomeSubPage = viewModel::consumeRequestedHomeSubPage,
                            onHomePagesCountChanged = { totalHomePages = it },
                            onRemoveCustomWidget = viewModel::removeCustomWidget,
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
                            mathResult = viewModel.evaluateQuickMath(uiState.searchQuery),
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onWebSearch = viewModel::searchWeb,
                            onMapsSearch = viewModel::searchMaps,
                            onDialNumber = viewModel::dialNumber,
                            onClearRecentSearches = viewModel::clearRecentSearches
                        )

                    AnimatedVisibility(
                        visible = uiState.showAppDrawer,
                        enter = slideInVertically(
                            initialOffsetY = { it / 2 },
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                        ) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                    ) {
                        AppDrawerSheet(
                            uiState = uiState,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onSelectCategory = viewModel::selectDrawerCategory,
                            onLaunchApp = viewModel::launchApp,
                            onLongPressApp = viewModel::showContextMenu,
                            onDismiss = viewModel::dismissAllOverlays
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.showControlCenter,
                        enter = slideInVertically(
                            initialOffsetY = { -it / 3 },
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                        ) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it / 3 }) + fadeOut()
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
                        enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 5 }),
                        exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 5 })
                    ) {
                        SpotlightSearchOverlay(
                            uiState = uiState,
                            mathResult = viewModel.evaluateQuickMath(uiState.searchQuery),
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
                            initialOffsetY = { it / 3 },
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                        ) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut()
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
                            onSetAlwaysOnOverlay = viewModel::setAlwaysOnOverlay,
                            onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                            onSyncSystemWallpaper = viewModel::syncCurrentWallpaperToSystem,
                            onRebuildFolders = viewModel::rebuildHomeFolders,
                            onUnhideApp = viewModel::toggleHideApp,
                            onOpenLockScreen = viewModel::openLockScreen,
                            onOpenDefaultLauncher = requestDefaultLauncher,
                            onDismiss = viewModel::dismissAllOverlays
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.expandedFolder != null,
                        enter = fadeIn() + scaleIn(initialScale = 0.92f),
                        exit = fadeOut() + scaleOut(targetScale = 0.92f)
                    ) {
                        uiState.expandedFolder?.let { folder ->
                            FolderOverlayDialog(
                                folder = folder,
                                uiState = uiState,
                                onLaunchApp = viewModel::launchApp,
                                onLongPressApp = viewModel::showContextMenu,
                                onRenameFolder = viewModel::renameFolder,
                                onRemoveAppFromFolder = viewModel::removeAppFromFolder,
                                onDismiss = viewModel::dismissFolder
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = uiState.showAddWidgetDialog,
                        enter = fadeIn() + scaleIn(initialScale = 0.94f),
                        exit = fadeOut() + scaleOut(targetScale = 0.94f)
                    ) {
                        AddCustomWidgetDialog(
                            config = uiState.config,
                            existingWidget = uiState.editingWidget,
                            defaultPageIndex = uiState.pendingWidgetPageIndex,
                            totalHomePages = totalHomePages,
                            onPersistWidgetImage = viewModel::persistWidgetImage,
                            onSaveWidget = viewModel::saveCustomWidget,
                            onDeleteWidget = viewModel::removeCustomWidget,
                            onDismiss = viewModel::dismissAddWidgetDialog
                        )
                    }

                    // iOS AssistiveTouch Floating Orb (accessible across Home, Drawer, Library)
                    if (uiState.config.assistiveTouchEnabled &&
                        !uiState.showLockScreen &&
                        !uiState.showControlCenter &&
                        !uiState.showCustomizationStudio &&
                        !uiState.showAddWidgetDialog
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
                            onToggleDynamicIsland = {
                                viewModel.updateConfig { it.copy(showDynamicIsland = true) }
                                viewModel.toggleIslandExpanded()
                            },
                            onOpenLockScreen = viewModel::openLockScreen,
                            onOpenStudio = { viewModel.openCustomizationStudio(StudioTab.PRESETS) }
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.showLockScreen,
                        enter = fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
                    ) {
                        IosLockScreenOverlay(
                            uiState = uiState,
                            onUnlock = viewModel::unlockScreen,
                            onToggleTorch = viewModel::toggleTorch,
                            onOpenCamera = viewModel::openCamera
                        )
                    }

                    uiState.contextMenuApp?.let { app ->
                        AppContextMenuDialog(
                            app = app,
                            iconBitmap = uiState.appIcons[app.packageName],
                            config = uiState.config,
                            onTogglePinHome = { viewModel.togglePinToHome(app) },
                            onToggleDock = { viewModel.toggleDockApp(app) },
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
            }
            intent.hasCategory(Intent.CATEGORY_LAUNCHER) -> {
                viewModel.openCustomizationStudio(StudioTab.PRESETS)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshApps()
        viewModel.refreshDefaultLauncherStatus()
        viewModel.refreshTelemetryNow()
        viewModel.refreshLiveActivityNow()
    }
}
