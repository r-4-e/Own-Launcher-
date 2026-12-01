package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.SystemActivityMonitor
import com.example.model.FocusMode
import com.example.model.LauncherConfig
import com.example.model.LauncherUiState
import com.example.model.LockNotificationStyle
import com.example.model.LockScreenNotification
import com.example.model.LockWallpaperPreset
import com.example.ui.components.LiquidGlassLockClock
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LockScreenComplicationsRow
import com.example.ui.components.LockScreenMediaPlayerCard
import com.example.ui.components.LockScreenNotificationStack
import com.example.ui.components.rememberLockDepthCutoutBitmap
import com.example.ui.components.resolveLockWallpaperSource
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IosLockScreenOverlay(
    uiState: LauncherUiState,
    onUnlock: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenCamera: () -> Unit,
    onUpdateConfig: ((LauncherConfig) -> LauncherConfig) -> Unit = {},
    onCustomLockPhotoPicked: (Uri) -> Unit = {},
    onSyncLockToSystem: () -> Unit = {},
    onOpenNotification: (LockScreenNotification) -> Unit = {},
    onDismissNotification: (String) -> Unit = {},
    onClearAllNotifications: () -> Unit = {},
    onOpenNotificationAccess: () -> Unit = {},
    onToggleMediaPlay: () -> Unit = {},
    onSkipMedia: () -> Unit = {},
    onPreviousMedia: () -> Unit = {},
    onOpenMediaSourceApp: (String) -> Unit = {},
    startInCustomizeMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val config = uiState.config
    val liveActivity = uiState.liveActivity
    val albumArt by SystemActivityMonitor.albumArt.collectAsStateWithLifecycle()

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(5000L)
        }
    }

    val timeFmt = remember(config.use24HourClock) {
        SimpleDateFormat(if (config.use24HourClock) "HH:mm" else "H:mm", Locale.getDefault())
    }
    val dateFmt = remember { SimpleDateFormat("EEE MMM d", Locale.getDefault()) }

    var isCustomizing by remember(startInCustomizeMode) { mutableStateOf(startInCustomizeMode) }
    var draftScale by remember(config.lockClockScale, isCustomizing) { mutableFloatStateOf(config.lockClockScale) }
    var draftDepth by remember(config.lockDepthEffect, isCustomizing) { mutableStateOf(config.lockDepthEffect) }
    var draftTopWidget by remember(config.lockShowTopWidget, isCustomizing) { mutableStateOf(config.lockShowTopWidget) }
    var draftBottomWidgets by remember(config.lockShowBottomWidgets, isCustomizing) { mutableStateOf(config.lockShowBottomWidgets) }
    var draftNotifStyle by remember(config.lockNotificationStyle, isCustomizing) { mutableStateOf(config.lockNotificationStyle) }
    var notificationsExpanded by remember { mutableStateOf(false) }

    val effectiveScale = if (isCustomizing) draftScale else config.lockClockScale
    val effectiveDepth = if (isCustomizing) draftDepth else config.lockDepthEffect
    val effectiveTopWidget = if (isCustomizing) draftTopWidget else config.lockShowTopWidget
    val effectiveBottomWidgets = if (isCustomizing) draftBottomWidgets else config.lockShowBottomWidgets
    val effectiveNotifStyle = if (isCustomizing) draftNotifStyle else config.lockNotificationStyle

    val lockPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onCustomLockPhotoPicked(uri)
    }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "lockDrag"
    )
    val unlockProgress = (-animatedOffsetY / 360f).coerceIn(0f, 1f)

    val depthCutout = rememberLockDepthCutoutBitmap(
        config = config,
        enabled = effectiveDepth && !notificationsExpanded
    )

    val clockTintColor = when (config.lockWallpaperPreset) {
        LockWallpaperPreset.ANGEL_ASCENSION -> Color(0xFFF3D5A5)
        LockWallpaperPreset.CRIMSON_VELVET -> Color(0xFFFDE68A)
        LockWallpaperPreset.SEPIA_RENAISSANCE -> Color(0xFFE7CBA0)
        LockWallpaperPreset.OCHRE_FRESCO -> Color(0xFFFDE047)
        else -> MaterialTheme.colorScheme.primary
    }

    val mediaActive = liveActivity.hasActiveMediaSession || liveActivity.isMusicPlaying || uiState.timerState.mediaPlaying

    Box(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedOffsetY.roundToInt()) }
            .graphicsLayer { alpha = 1f - (unlockProgress * 0.45f) }
            .pointerInput(isCustomizing) {
                if (!isCustomizing) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dy ->
                            dragOffsetY = (dragOffsetY + dy).coerceAtMost(0f)
                        },
                        onDragEnd = {
                            if (dragOffsetY < -140f) {
                                onUnlock()
                            }
                            dragOffsetY = 0f
                        },
                        onDragCancel = { dragOffsetY = 0f }
                    )
                }
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (notificationsExpanded) notificationsExpanded = false
                },
                onLongClick = {
                    if (!isCustomizing) {
                        draftScale = config.lockClockScale
                        draftDepth = config.lockDepthEffect
                        draftTopWidget = config.lockShowTopWidget
                        draftBottomWidgets = config.lockShowBottomWidgets
                        draftNotifStyle = config.lockNotificationStyle
                        isCustomizing = true
                    }
                }
            )
            .testTag("ios_lock_screen")
    ) {
        // 1. Full-bleed Lock Screen Wallpaper (defaults hardcore to the practical Angel Ascension photo)
        LockWallpaperLayer(
            config = config,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle atmospheric legibility vignette (lighter in middle so angel/subject radiates cleanly)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.24f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.42f)
                        )
                    )
                )
        )

        // 2. Clock Layer (sits behind foreground Depth Cutout!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + if (isCustomizing) 54.dp else 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiquidGlassLockClock(
                dateText = dateFmt.format(now),
                timeText = timeFmt.format(now),
                clockScale = effectiveScale,
                tintColor = clockTintColor,
                showTopWidget = effectiveTopWidget,
                weatherSummary = "19°",
                isCustomizing = isCustomizing,
                onClockScaleChange = { draftScale = it },
                onDateWidgetClick = if (isCustomizing) {
                    { draftTopWidget = !draftTopWidget }
                } else null
            )
        }

        // 3. Foreground Subject Depth Effect Cutout Overlay (angel wings/head/clouds overlap lower digits)
        if (depthCutout != null) {
            Image(
                bitmap = depthCutout,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("lock_depth_cutout_overlay")
            )
        }

        // 4. Foreground Interactive Layer: Status Strip / Customize Header / Widgets / Notifications / Media / Controls
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + 8.dp, bottom = navBottom + 18.dp, start = 18.dp, end = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Normal subtle status bar vs Customize Cancel / Done pills
            if (isCustomizing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { isCustomizing = false },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.36f),
                        modifier = Modifier.testTag("lock_customize_cancel")
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                        )
                    }
                    Surface(
                        onClick = {
                            onUpdateConfig {
                                it.copy(
                                    lockClockScale = draftScale,
                                    lockDepthEffect = draftDepth,
                                    lockShowTopWidget = draftTopWidget,
                                    lockShowBottomWidgets = draftBottomWidgets,
                                    lockNotificationStyle = draftNotifStyle
                                )
                            }
                            isCustomizing = false
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.28f),
                        modifier = Modifier
                            .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                            .testTag("lock_customize_done")
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(13.dp)
                        )
                        val leftLabel = if (config.activeFocusMode != FocusMode.PERSONAL) {
                            config.activeFocusMode.title
                        } else {
                            "Aether"
                        }
                        Text(
                            text = leftLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = uiState.telemetry.networkLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.24f),
                            modifier = Modifier.border(0.8.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        ) {
                            Text(
                                text = "${uiState.telemetry.batteryPercent}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Bottom/Lower-Middle Stack (leaves upper Angel & Clock area clean and visible)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isCustomizing) {
                    // Depth Effect Toggle & Quick Wallpaper / Widget Customization Strip (Reference #5)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { draftDepth = !draftDepth },
                            shape = CircleShape,
                            color = if (draftDepth) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.40f),
                            modifier = Modifier
                                .border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape)
                                .testTag("lock_depth_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Layers, contentDescription = "Depth Effect", tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (draftDepth) "Depth On" else "Depth Off",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            onClick = { draftBottomWidgets = !draftBottomWidgets },
                            shape = CircleShape,
                            color = if (draftBottomWidgets) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.40f),
                            modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Widgets, contentDescription = "Widgets", tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (draftBottomWidgets) "Widgets On" else "Widgets Off",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    if (draftBottomWidgets) {
                        LockScreenComplicationsRow(
                            batteryPercent = uiState.telemetry.batteryPercent,
                            isCharging = uiState.telemetry.isCharging,
                            focusMode = config.activeFocusMode,
                            isCustomizing = true
                        )
                    }

                    // Lock Wallpaper Presets + Notification Style + System Lock Sync
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        glassIntensity = 0.78f,
                        specularBorders = true,
                        tintColor = Color(0xFF121622),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            lockPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        label = { Text("Photo") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                                        },
                                        shape = CircleShape
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = onSyncLockToSystem,
                                        label = { Text("Set Phone Lock") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Wallpaper, null, modifier = Modifier.size(16.dp))
                                        },
                                        shape = CircleShape
                                    )
                                }
                                items(LockWallpaperPreset.entries.filter { it != LockWallpaperPreset.CUSTOM_PHOTO }) { preset ->
                                    FilterChip(
                                        selected = config.lockWallpaperPreset == preset,
                                        onClick = {
                                            onUpdateConfig { it.copy(lockWallpaperPreset = preset) }
                                        },
                                        label = { Text(preset.title) },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color.White.copy(alpha = 0.25f),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Notifications, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                                LockNotificationStyle.entries.forEach { nStyle ->
                                    FilterChip(
                                        selected = draftNotifStyle == nStyle,
                                        onClick = { draftNotifStyle = nStyle },
                                        label = { Text(nStyle.title) },
                                        shape = CircleShape
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Normal Lock Screen Mode: Circular Complications (compact) + Real Notifications + Media Player
                    if (effectiveBottomWidgets && !notificationsExpanded) {
                        LockScreenComplicationsRow(
                            batteryPercent = uiState.telemetry.batteryPercent,
                            isCharging = uiState.telemetry.isCharging,
                            focusMode = config.activeFocusMode
                        )
                    }

                    LockScreenNotificationStack(
                        notifications = liveActivity.notifications,
                        hasNotificationAccess = liveActivity.hasNotificationAccess,
                        style = effectiveNotifStyle,
                        appIcons = uiState.appIcons,
                        isExpanded = notificationsExpanded,
                        onToggleExpanded = { notificationsExpanded = it },
                        onOpenNotification = onOpenNotification,
                        onDismissNotification = onDismissNotification,
                        onClearAll = onClearAllNotifications,
                        onEnableNotificationAccess = onOpenNotificationAccess
                    )

                    AnimatedVisibility(
                        visible = mediaActive,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val title = liveActivity.musicTitle.ifBlank { uiState.timerState.trackTitle }
                        val artist = liveActivity.musicArtist.ifBlank { uiState.timerState.trackArtist }
                        val sourcePkg = liveActivity.musicSourcePackage
                        LockScreenMediaPlayerCard(
                            title = title,
                            artist = artist,
                            isPlaying = liveActivity.isMusicPlaying || uiState.timerState.mediaPlaying,
                            positionMs = liveActivity.musicPositionMs,
                            durationMs = liveActivity.musicDurationMs,
                            albumArt = albumArt,
                            sourceIcon = sourcePkg?.let { uiState.appIcons[it] },
                            onPrevious = onPreviousMedia,
                            onPlayPause = onToggleMediaPlay,
                            onNext = onSkipMedia,
                            onOpenSourceApp = {
                                if (!sourcePkg.isNullOrBlank()) {
                                    onOpenMediaSourceApp(sourcePkg)
                                }
                            }
                        )
                    }
                }

                // Bottom Bar: Flashlight (Left) | Unlock / Dynamic Pill (Center) | Camera (Right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onToggleTorch,
                        shape = CircleShape,
                        color = if (uiState.telemetry.torchEnabled) {
                            Color.White
                        } else {
                            Color.Black.copy(alpha = 0.42f)
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .border(0.9.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                            .testTag("lock_torch_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (uiState.telemetry.torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                contentDescription = "Flashlight",
                                tint = if (uiState.telemetry.torchEnabled) Color(0xFF0B1120) else Color.White
                            )
                        }
                    }

                    if (isCustomizing) {
                        Text(
                            text = "Dynamic",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassSurface(
                                    shape = CircleShape,
                                    glassIntensity = config.glassIntensity,
                                    specularBorders = true,
                                    blendPreset = config.blendPreset,
                                    modifier = Modifier
                                        .clickable { onUnlock() }
                                        .testTag("lock_unlock_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Rounded.KeyboardArrowUp, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Text("Unlock", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    }
                                }

                                Surface(
                                    onClick = {
                                        draftScale = config.lockClockScale
                                        draftDepth = config.lockDepthEffect
                                        draftTopWidget = config.lockShowTopWidget
                                        draftBottomWidgets = config.lockShowBottomWidgets
                                        draftNotifStyle = config.lockNotificationStyle
                                        isCustomizing = true
                                    },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.38f),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .border(0.8.dp, Color.White.copy(alpha = 0.32f), CircleShape)
                                        .testTag("lock_customize_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Tune, contentDescription = "Customize Lock Screen", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.72f))
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenCamera,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.42f),
                        modifier = Modifier
                            .size(52.dp)
                            .border(0.9.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                            .testTag("lock_camera_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Open Camera",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockWallpaperLayer(
    config: LauncherConfig,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val (resId, filePath) = remember(
        config.lockWallpaperPreset,
        config.customLockWallpaperPath,
        config.wallpaperPreset,
        config.customWallpaperPath
    ) {
        resolveLockWallpaperSource(config)
    }

    Box(modifier = modifier.background(Color(0xFF0A0B10))) {
        Crossfade(
            targetState = Pair(resId, filePath),
            animationSpec = tween(durationMillis = if (config.animationsEnabled) 260 else 0),
            label = "lock_wallpaper_crossfade"
        ) { (targetRes, targetFilePath) ->
            val file = remember(targetFilePath) {
                targetFilePath?.let { File(it) }?.takeIf { it.exists() }
            }
            if (file != null) {
                val request = remember(file, context) {
                    ImageRequest.Builder(context)
                        .data(file)
                        .size(1600)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = "Lock screen photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = targetRes ?: R.drawable.img_lock_angel_ascension),
                    contentDescription = "Lock screen artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
