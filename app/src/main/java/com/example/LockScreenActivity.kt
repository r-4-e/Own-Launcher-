package com.example

import android.app.KeyguardManager
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.AetherLockCoordinator
import com.example.ui.components.LocalAetherVisualConfig
import com.example.ui.screens.IosLockScreenOverlay
import com.example.ui.theme.AetherTheme
import com.example.ui.theme.ObsidianBase
import com.example.viewmodel.LauncherViewModel

class LockScreenActivity : ComponentActivity() {

    companion object {
        @Volatile
        var isShowing: Boolean = false

        @Volatile
        var lastUnlockedAtMs: Long = 0L
    }

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isShowing = true
        window.setBackgroundDrawableResource(android.R.color.black)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            // Block Back button from bypassing Aether Lock Screen while locked
            BackHandler(enabled = true) { }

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
                        IosLockScreenOverlay(
                            uiState = uiState,
                            onUnlock = { unlockAndFinish() },
                            onVerifyPasscode = viewModel::verifyLockPasscode,
                            onToggleTorch = viewModel::toggleTorch,
                            onOpenCamera = {
                                viewModel.openCamera()
                                unlockAndFinish()
                            },
                            onUpdateConfig = viewModel::updateConfig,
                            onCustomLockPhotoPicked = viewModel::onCustomLockWallpaperPicked,
                            onSyncLockToSystem = { viewModel.syncLockWallpaperToSystem(silent = false) },
                            onOpenNotification = { item ->
                                viewModel.openLockNotification(item)
                                unlockAndFinish()
                            },
                            onDismissNotification = viewModel::dismissLockNotification,
                            onClearAllNotifications = viewModel::clearAllLockNotifications,
                            onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                            onToggleMediaPlay = viewModel::toggleMediaPlay,
                            onSkipMedia = viewModel::skipTrack,
                            onPreviousMedia = viewModel::previousTrack,
                            onOpenMediaSourceApp = { pkg ->
                                uiState.allApps.find { it.packageName == pkg }?.let { app ->
                                    viewModel.launchApp(app)
                                    unlockAndFinish()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isShowing = true
        viewModel.refreshTelemetryNow()
        viewModel.refreshLiveActivityNow()
    }

    override fun onResume() {
        super.onResume()
        isShowing = true
        AetherLockCoordinator.onLockActivityResumed()
        viewModel.refreshTelemetryNow()
        viewModel.refreshLiveActivityNow()
    }

    override fun onPause() {
        AetherLockCoordinator.onLockActivityPaused()
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        AetherLockCoordinator.onLockActivityPaused()
        isShowing = false
    }

    override fun onDestroy() {
        AetherLockCoordinator.onLockActivityPaused()
        isShowing = false
        super.onDestroy()
    }

    private fun unlockAndFinish() {
        isShowing = false
        val now = SystemClock.elapsedRealtime()
        lastUnlockedAtMs = now
        AetherLockCoordinator.markUnlocked(now)
        viewModel.unlockScreen()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val km = getSystemService(KeyguardManager::class.java)
            if (km?.isKeyguardLocked == true && !km.isKeyguardSecure) {
                runCatching { km.requestDismissKeyguard(this, null) }
            }
        }
        finishAndRemoveTask()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, android.R.anim.fade_out)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, android.R.anim.fade_out)
        }
    }
}
