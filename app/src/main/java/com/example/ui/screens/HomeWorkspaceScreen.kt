package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.ClockStyle
import com.example.model.FocusMode
import com.example.model.LauncherUiState
import com.example.model.StudioTab
import com.example.ui.components.AppIconTile
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWorkspaceScreen(
    uiState: LauncherUiState,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onUnpinHomeApp: (AppEntry) -> Unit,
    onToggleIsland: () -> Unit,
    onSelectFocus: (FocusMode) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleMedia: () -> Unit,
    onSkipMedia: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenDrawerCategory: (AppCategory) -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenSpotlight: () -> Unit,
    onOpenStudio: (StudioTab) -> Unit,
    onTriggerDoubleTap: () -> Unit,
    onTriggerSwipeDown: () -> Unit,
    onToggleHomeEditMode: (Boolean) -> Unit,
    onUpdateQuickNote: (String) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var containerWidthPx by remember { mutableFloatStateOf(1080f) }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val parallaxOffset = (pagerState.currentPage - 1) + pagerState.currentPageOffsetFraction

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerWidthPx = it.width.toFloat().coerceAtLeast(1f) }
    ) {
        // Wallpaper with live parallax, blur, and focus dimming
        WallpaperBackdrop(
            config = config,
            parallaxProgress = parallaxOffset
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + 6.dp, bottom = navBottom + 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Status & Dynamic Island Bar (also acts as quick gesture target!)
            TopStatusAndIslandBar(
                uiState = uiState,
                onToggleIsland = onToggleIsland,
                onSelectFocus = onSelectFocus,
                onToggleTimer = onToggleTimer,
                onResetTimer = onResetTimer,
                onToggleMedia = onToggleMedia,
                onSkipMedia = onSkipMedia,
                onOpenStudio = { onOpenStudio(StudioTab.PRESETS) },
                onOpenControlCenter = onOpenControlCenter,
                onOpenSpotlight = onOpenSpotlight
            )

            // Horizontal 3-Page Launcher Workspace
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> SmartGlanceWidgetsPage(
                        uiState = uiState,
                        onToggleTimer = onToggleTimer,
                        onResetTimer = onResetTimer,
                        onUpdateQuickNote = onUpdateQuickNote,
                        onOpenControlCenter = onOpenControlCenter,
                        onOpenStudio = { onOpenStudio(StudioTab.GLASS_WALL) },
                        onOpenCamera = onOpenCamera,
                        onOpenSystemSettings = onOpenSystemSettings
                    )
                    1 -> MainHomePage(
                        uiState = uiState,
                        containerWidthPx = containerWidthPx,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onUnpinHomeApp = onUnpinHomeApp,
                        onOpenDrawer = onOpenDrawer,
                        onOpenControlCenter = onOpenControlCenter,
                        onOpenStudio = { onOpenStudio(StudioTab.PRESETS) },
                        onTriggerDoubleTap = onTriggerDoubleTap,
                        onTriggerSwipeDown = onTriggerSwipeDown,
                        onToggleEditMode = onToggleHomeEditMode,
                        onJumpToGlance = { scope.launch { pagerState.animateScrollToPage(0) } }
                    )
                    2 -> AppLibraryPage(
                        uiState = uiState,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onOpenCategory = onOpenDrawerCategory,
                        onOpenAllApps = onOpenDrawer
                    )
                }
            }

            // Bottom Navigation / Action Pill + Page Dots + Floating Liquid Glass Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Page indicator & Quick Search / Drawer / Customize capsule
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Page indicator dots
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.24f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val pageLabels = listOf("Glance", "Home", "Library")
                        repeat(3) { idx ->
                            val selected = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .size(width = if (selected) 18.dp else 6.dp, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else Color.White.copy(alpha = 0.4f)
                                    )
                                    .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                                    .testTag("home_page_dot_${pageLabels[idx].lowercase()}")
                            )
                        }
                    }

                    // Search Pill
                    LiquidGlassSurface(
                        shape = CircleShape,
                        glassIntensity = config.glassIntensity,
                        specularBorders = config.specularBorders,
                        blendPreset = config.blendPreset,
                        modifier = Modifier
                            .clickable { onOpenSpotlight() }
                            .testTag("home_search_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Spotlight Search",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }

                    // All Apps Drawer quick pill
                    LiquidGlassSurface(
                        shape = CircleShape,
                        glassIntensity = config.glassIntensity,
                        specularBorders = config.specularBorders,
                        blendPreset = config.blendPreset,
                        modifier = Modifier
                            .clickable { onOpenDrawer() }
                            .testTag("home_drawer_pill")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = "Open App Drawer",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // System Studio quick pill
                    LiquidGlassSurface(
                        shape = CircleShape,
                        glassIntensity = config.glassIntensity,
                        specularBorders = config.specularBorders,
                        blendPreset = config.blendPreset,
                        modifier = Modifier
                            .clickable { onOpenStudio(StudioTab.PRESETS) }
                            .testTag("home_studio_pill")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DashboardCustomize,
                                contentDescription = "Open System Studio",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Floating Liquid Glass Dock
                if (config.showDock) {
                    val appMap = remember(uiState.allApps) { uiState.allApps.associateBy { it.packageName } }
                    val dockApps = config.dockPackages
                        .filter { it !in config.hiddenPackages }
                        .mapNotNull { appMap[it] }

                    if (dockApps.isNotEmpty()) {
                        val dockContent: @Composable () -> Unit = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                dockApps.forEach { app ->
                                    AppIconTile(
                                        app = app,
                                        iconBitmap = uiState.appIcons[app.packageName],
                                        config = config,
                                        showLabel = false,
                                        isEditMode = uiState.isHomeEditMode,
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { onLongPressApp(app) }
                                    )
                                }
                            }
                        }

                        if (config.dockFloatingGlass) {
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(30.dp),
                                glassIntensity = config.glassIntensity,
                                specularBorders = config.specularBorders,
                                blendPreset = config.blendPreset,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("floating_glass_dock")
                            ) {
                                dockContent()
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("floating_dock_flat")
                            ) {
                                dockContent()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopStatusAndIslandBar(
    uiState: LauncherUiState,
    onToggleIsland: () -> Unit,
    onSelectFocus: (FocusMode) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleMedia: () -> Unit,
    onSkipMedia: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenSpotlight: () -> Unit
) {
    var currentTimeText by remember { mutableStateOf("") }
    LaunchedEffect(uiState.config.use24HourClock) {
        val pattern = if (uiState.config.use24HourClock) "HH:mm" else "h:mm"
        val fmt = SimpleDateFormat(pattern, Locale.getDefault())
        while (true) {
            currentTimeText = fmt.format(Date())
            delay(5000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        // Left: Compact time & Search tap target
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .clip(CircleShape)
                .clickable { onOpenSpotlight() }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = currentTimeText,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }

        // Center: iOS 26 Dynamic Island + Live Activities
        if (uiState.config.showDynamicIsland) {
            DynamicIslandPill(
                config = uiState.config,
                telemetry = uiState.telemetry,
                timerState = uiState.timerState,
                isExpanded = uiState.isIslandExpanded,
                onToggleExpand = onToggleIsland,
                onSelectFocus = onSelectFocus,
                onToggleTimer = onToggleTimer,
                onResetTimer = onResetTimer,
                onToggleMedia = onToggleMedia,
                onSkipMedia = onSkipMedia,
                onOpenStudio = onOpenStudio,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        // Right: Control Center quick trigger pill
        if (!uiState.isIslandExpanded) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.25f))
                    .border(0.7.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .clickable { onOpenControlCenter() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("top_control_center_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = "Control Center",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Open Control Center",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun MainHomePage(
    uiState: LauncherUiState,
    containerWidthPx: Float,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onUnpinHomeApp: (AppEntry) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenStudio: () -> Unit,
    onTriggerDoubleTap: () -> Unit,
    onTriggerSwipeDown: () -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
    onJumpToGlance: () -> Unit
) {
    val config = uiState.config
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(5000L)
        }
    }

    val timeFmt = remember(config.use24HourClock) {
        SimpleDateFormat(if (config.use24HourClock) "HH:mm" else "h:mm", Locale.getDefault())
    }
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    val appMap = remember(uiState.allApps) { uiState.allApps.associateBy { it.packageName } }
    val pinnedApps = remember(config.pinnedHomePackages, config.hiddenPackages, appMap) {
        config.pinnedHomePackages
            .filter { it !in config.hiddenPackages }
            .mapNotNull { appMap[it] }
    }

    var accumulatedVerticalDrag by remember { mutableFloatStateOf(0f) }
    var dragStartX by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .pointerInput(config.swipeDownAction, config.doubleTapAction, containerWidthPx) {
                detectTapGestures(
                    onDoubleTap = { onTriggerDoubleTap() },
                    onLongPress = { onToggleEditMode(!uiState.isHomeEditMode) }
                )
            }
            .pointerInput(config.swipeDownAction, containerWidthPx) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        accumulatedVerticalDrag = 0f
                        dragStartX = offset.x
                    },
                    onVerticalDrag = { _, dragAmount ->
                        accumulatedVerticalDrag += dragAmount
                    },
                    onDragEnd = {
                        when {
                            accumulatedVerticalDrag < -85f -> onOpenDrawer()
                            accumulatedVerticalDrag > 85f -> {
                                if (dragStartX > containerWidthPx * 0.58f) {
                                    onOpenControlCenter()
                                } else {
                                    onTriggerSwipeDown()
                                }
                            }
                        }
                        accumulatedVerticalDrag = 0f
                    }
                )
            }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Hero Depth Clock (iOS 26 + Android 16 Expressive typography)
        val clockFont = when (config.clockStyle) {
            ClockStyle.EDITORIAL_SERIF -> PlayfairDisplayFamily
            ClockStyle.MODERN_GEOMETRIC -> PlusJakartaSansFamily
            ClockStyle.BOLD_EXPRESSIVE -> SpaceGroteskFamily
        }
        val clockWeight = when (config.clockStyle) {
            ClockStyle.EDITORIAL_SERIF -> FontWeight.Bold
            ClockStyle.MODERN_GEOMETRIC -> FontWeight.SemiBold
            ClockStyle.BOLD_EXPRESSIVE -> FontWeight.Bold
        }

        Text(
            text = timeFmt.format(now),
            style = TextStyle(
                fontFamily = clockFont,
                fontWeight = clockWeight,
                fontSize = 68.sp,
                letterSpacing = (-2.5).sp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White,
                        Color.White.copy(alpha = 0.82f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
                    )
                ),
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.35f),
                    offset = Offset(0f, 6f),
                    blurRadius = 18f
                )
            ),
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onOpenStudio() }
                .testTag("home_hero_clock")
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Android 16 At-A-Glance Expressive Pill
        LiquidGlassSurface(
            shape = CircleShape,
            glassIntensity = config.glassIntensity,
            specularBorders = config.specularBorders,
            blendPreset = config.blendPreset,
            modifier = Modifier
                .clickable { onJumpToGlance() }
                .testTag("home_at_a_glance_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = dateFmt.format(now),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
                Text("•", color = Color.White.copy(alpha = 0.5f))
                Text(
                    text = "${uiState.telemetry.batteryPercent}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("•", color = Color.White.copy(alpha = 0.5f))
                Text(
                    text = config.activeFocusMode.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // Home Edit Mode Toolbar
        AnimatedVisibility(
            visible = uiState.isHomeEditMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    glassIntensity = 0.8f,
                    specularBorders = true,
                    blendPreset = config.blendPreset
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Home Layout",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Surface(
                            onClick = onOpenStudio,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Customize",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Surface(
                            onClick = { onToggleEditMode(false) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Done editing",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Done",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Pinned Apps Grid
        if (pinnedApps.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    glassIntensity = config.glassIntensity,
                    specularBorders = config.specularBorders,
                    blendPreset = config.blendPreset,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Clean Glass Canvas",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Swipe up for all apps, or long-press any app to pin it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        FilledTonalButton(onClick = onOpenDrawer) {
                            Text("Browse Installed Apps")
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(config.gridColumns),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("home_pinned_grid"),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(pinnedApps, key = { it.packageName }) { app ->
                    AppIconTile(
                        app = app,
                        iconBitmap = uiState.appIcons[app.packageName],
                        config = config,
                        isEditMode = uiState.isHomeEditMode,
                        onRemoveFromHome = { onUnpinHomeApp(app) },
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongPressApp(app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartGlanceWidgetsPage(
    uiState: LauncherUiState,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onUpdateQuickNote: (String) -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenSystemSettings: (String) -> Unit
) {
    val config = uiState.config
    val telemetry = uiState.telemetry
    val timer = uiState.timerState

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 18.dp)
            .testTag("smart_glance_page"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Smart Glance",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${config.activeFocusMode.title} • ${config.activeFocusMode.tagline}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                Surface(
                    onClick = onOpenStudio,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Widgets",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Device Health & Telemetry Widget
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = "Battery",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("Device Telemetry", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Text(
                            text = telemetry.networkLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Battery", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                            Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            LinearProgressIndicator(
                                progress = { telemetry.batteryPercent / 100f },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                            )
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Storage, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(13.dp))
                                Text("Storage", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                            }
                            Text(
                                text = String.format(Locale.US, "%.0f / %.0f GB", telemetry.storageUsedGb, telemetry.storageTotalGb),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            val storageFraction = (telemetry.storageUsedGb / telemetry.storageTotalGb.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { storageFraction },
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // Focus Pomodoro Widget
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Deep Focus Timer", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        val m = timer.remainingSeconds / 60
                        val s = timer.remainingSeconds % 60
                        Text(
                            text = String.format("%02d:%02d", m, s),
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(
                            onClick = onToggleTimer,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Toggle Focus Timer"
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onResetTimer,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset Timer")
                        }
                    }
                }
            }
        }

        // Quick Scratchpad Note Widget
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.EditNote, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Quick Note", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    BasicTextField(
                        value = config.quickNote,
                        onValueChange = onUpdateQuickNote,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White.copy(alpha = 0.92f)),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(12.dp)
                            .testTag("glance_quick_note_input")
                    )
                }
            }
        }

        // Quick System Actions Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlanceActionTile(
                    icon = Icons.Rounded.Tune,
                    label = "Controls",
                    onClick = onOpenControlCenter,
                    config = config,
                    modifier = Modifier.weight(1f)
                )
                GlanceActionTile(
                    icon = Icons.Rounded.CameraAlt,
                    label = "Camera",
                    onClick = onOpenCamera,
                    config = config,
                    modifier = Modifier.weight(1f)
                )
                GlanceActionTile(
                    icon = Icons.Rounded.DashboardCustomize,
                    label = "Studio",
                    onClick = onOpenStudio,
                    config = config,
                    modifier = Modifier.weight(1f)
                )
                GlanceActionTile(
                    icon = Icons.Rounded.Settings,
                    label = "System",
                    onClick = { onOpenSystemSettings(Settings.ACTION_SETTINGS) },
                    config = config,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun GlanceActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    config: com.example.model.LauncherConfig,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        glassIntensity = config.glassIntensity,
        specularBorders = config.specularBorders,
        blendPreset = config.blendPreset,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
        }
    }
}

@Composable
private fun AppLibraryPage(
    uiState: LauncherUiState,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenCategory: (AppCategory) -> Unit,
    onOpenAllApps: () -> Unit
) {
    val config = uiState.config
    val visibleApps = remember(uiState.allApps, config.hiddenPackages) {
        uiState.allApps.filter { it.packageName !in config.hiddenPackages }
    }
    val grouped = remember(visibleApps) {
        AppCategory.entries.mapNotNull { category ->
            val list = visibleApps.filter { it.category == category }
            if (list.isEmpty()) null else category to list
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 18.dp)
            .testTag("app_library_page")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("App Library", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    "${visibleApps.size} installed apps organized automatically",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
            Surface(
                onClick = onOpenAllApps,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "A–Z List",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(grouped, key = { it.first.name }) { (category, apps) ->
                AppLibraryFolderCard(
                    category = category,
                    apps = apps,
                    uiState = uiState,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    onOpenCategory = { onOpenCategory(category) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppLibraryFolderCard(
    category: AppCategory,
    apps: List<AppEntry>,
    uiState: LauncherUiState,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenCategory: () -> Unit
) {
    val config = uiState.config
    LiquidGlassSurface(
        shape = RoundedCornerShape(28.dp),
        glassIntensity = config.glassIntensity,
        specularBorders = config.specularBorders,
        blendPreset = config.blendPreset,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenCategory() }
            .testTag("library_folder_${category.name}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${apps.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // 2x2 interactive folder grid (first 3 launch directly, 4th opens folder!)
            val topPair = apps.take(2)
            val third = apps.getOrNull(2)
            val remaining = apps.drop(3)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    topPair.forEach { app ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            AppIconTile(
                                app = app,
                                iconBitmap = uiState.appIcons[app.packageName],
                                config = config.copy(iconSize = com.example.model.IconSizeOption.COMPACT),
                                showLabel = false,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onLongPressApp(app) }
                            )
                        }
                    }
                    if (topPair.size < 2) Spacer(modifier = Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (third != null) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            AppIconTile(
                                app = third,
                                iconBitmap = uiState.appIcons[third.packageName],
                                config = config.copy(iconSize = com.example.model.IconSizeOption.COMPACT),
                                showLabel = false,
                                onClick = { onLaunchApp(third) },
                                onLongClick = { onLongPressApp(third) }
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .combinedClickable(onClick = onOpenCategory),
                        contentAlignment = Alignment.Center
                    ) {
                        if (remaining.size > 1) {
                            Text(
                                text = "+${remaining.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else if (remaining.size == 1) {
                            val lastApp = remaining.first()
                            AppIconTile(
                                app = lastApp,
                                iconBitmap = uiState.appIcons[lastApp.packageName],
                                config = config.copy(iconSize = com.example.model.IconSizeOption.COMPACT),
                                showLabel = false,
                                onClick = { onLaunchApp(lastApp) },
                                onLongClick = { onLongPressApp(lastApp) }
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = "View folder",
                                tint = Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
