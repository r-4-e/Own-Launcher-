package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.StudioTab
import com.example.ui.screens.AppContextMenuDialog
import com.example.ui.screens.AppDrawerSheet
import com.example.ui.screens.ControlCenterOverlay
import com.example.ui.screens.CustomizationStudioSheet
import com.example.ui.screens.HomeWorkspaceScreen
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

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.config.screenBrightness) {
                val attrs = window.attributes
                attrs.screenBrightness = if (uiState.config.screenBrightness < 0f) {
                    WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                } else {
                    uiState.config.screenBrightness.coerceIn(0.05f, 1f)
                }
                window.attributes = attrs
            }

            val hasActiveOverlay = uiState.showAppDrawer ||
                uiState.showControlCenter ||
                uiState.showSpotlight ||
                uiState.showCustomizationStudio ||
                uiState.isIslandExpanded ||
                uiState.contextMenuApp != null ||
                uiState.renameTargetApp != null ||
                uiState.isHomeEditMode

            BackHandler(enabled = hasActiveOverlay) {
                when {
                    uiState.renameTargetApp != null -> viewModel.dismissRenameDialog()
                    uiState.contextMenuApp != null -> viewModel.dismissContextMenu()
                    uiState.isIslandExpanded -> viewModel.collapseIsland()
                    uiState.isHomeEditMode -> viewModel.setHomeEditMode(false)
                    else -> viewModel.dismissAllOverlays()
                }
            }

            AetherTheme(
                accentTheme = uiState.config.accentTheme,
                focusMode = uiState.config.activeFocusMode
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    HomeWorkspaceScreen(
                        uiState = uiState,
                        onLaunchApp = viewModel::launchApp,
                        onLongPressApp = viewModel::showContextMenu,
                        onUnpinHomeApp = viewModel::togglePinToHome,
                        onToggleIsland = viewModel::toggleIslandExpanded,
                        onSelectFocus = viewModel::setFocusMode,
                        onToggleTimer = viewModel::toggleFocusTimer,
                        onResetTimer = viewModel::resetFocusTimer,
                        onToggleMedia = viewModel::toggleMediaPlay,
                        onSkipMedia = viewModel::skipTrack,
                        onOpenDrawer = {
                            viewModel.selectDrawerCategory(null)
                            viewModel.openAppDrawer()
                        },
                        onOpenDrawerCategory = { category ->
                            viewModel.selectDrawerCategory(category)
                            viewModel.openAppDrawer()
                        },
                        onOpenControlCenter = viewModel::openControlCenter,
                        onOpenSpotlight = viewModel::openSpotlight,
                        onOpenStudio = viewModel::openCustomizationStudio,
                        onTriggerDoubleTap = {
                            viewModel.triggerGestureAction(uiState.config.doubleTapAction)
                        },
                        onTriggerSwipeDown = {
                            viewModel.triggerGestureAction(uiState.config.swipeDownAction)
                        },
                        onToggleHomeEditMode = viewModel::setHomeEditMode,
                        onUpdateQuickNote = viewModel::updateQuickNote,
                        onOpenCamera = viewModel::openCamera,
                        onOpenSystemSettings = viewModel::openSystemSettings
                    )

                    // Android 16 Expressive App Drawer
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

                    // iOS 26 Liquid Glass Control Center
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
                            onGlassIntensityChange = { intensity ->
                                viewModel.updateConfig { it.copy(glassIntensity = intensity) }
                            },
                            onOpenCamera = viewModel::openCamera,
                            onOpenSystemSettings = viewModel::openSystemSettings,
                            onOpenDefaultLauncher = viewModel::openDefaultLauncherSettings,
                            onOpenStudio = { tab -> viewModel.openCustomizationStudio(tab) },
                            onDismiss = viewModel::dismissAllOverlays
                        )
                    }

                    // Universal Spotlight Search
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
                            onOpenControlCenter = viewModel::openControlCenter,
                            onToggleTorch = viewModel::toggleTorch,
                            onOpenDefaultLauncher = viewModel::openDefaultLauncherSettings,
                            onOpenSystemSettings = viewModel::openSystemSettings,
                            onWebSearch = viewModel::searchWeb,
                            onDismiss = viewModel::dismissAllOverlays
                        )
                    }

                    // Deep System Customization Studio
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
                            onApplyPreset = viewModel::applyBlendPreset,
                            onUpdateConfig = viewModel::updateConfig,
                            onCustomWallpaperPicked = viewModel::onCustomWallpaperPicked,
                            onUnhideApp = viewModel::toggleHideApp,
                            onOpenDefaultLauncher = viewModel::openDefaultLauncherSettings,
                            onDismiss = viewModel::dismissAllOverlays
                        )
                    }

                    // Long-Press App Context Menu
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

                    // Rename App Dialog
                    uiState.renameTargetApp?.let { app ->
                        RenameAppDialog(
                            app = app,
                            onSave = { newLabel -> viewModel.renameApp(app, newLabel) },
                            onDismiss = viewModel::dismissRenameDialog
                        )
                    }

                    // Transient Status Toast Pill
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

    override fun onResume() {
        super.onResume()
        viewModel.refreshApps()
        viewModel.refreshTelemetryNow()
    }
}
