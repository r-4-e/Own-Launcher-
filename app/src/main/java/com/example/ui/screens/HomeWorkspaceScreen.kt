package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.ClockStyle
import com.example.model.CustomPhotoWidget
import com.example.model.FocusMode
import com.example.model.HomeFolder
import com.example.model.IconSizeOption
import com.example.model.LauncherConfig
import com.example.model.LauncherUiState
import com.example.model.StudioTab
import com.example.model.WidgetSizeSpan
import com.example.ui.components.AetherHubTile
import com.example.ui.components.AppIconTile
import com.example.ui.components.CustomPhotoWidgetCard
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.HomeAestheticWidgetsSection
import com.example.ui.components.HomeFolderTile
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.resolveIconShape
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWorkspaceScreen(
    uiState: LauncherUiState,
    extraBlurDp: Dp = 0.dp,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onUnpinHomeApp: (AppEntry) -> Unit,
    onOpenFolder: (HomeFolder) -> Unit,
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
    onOpenAddWidget: (CustomPhotoWidget?) -> Unit,
    onRemoveCustomWidget: (String) -> Unit,
    onOpenLockScreen: () -> Unit,
    onTriggerDoubleTap: () -> Unit,
    onTriggerSwipeDown: () -> Unit,
    onToggleHomeEditMode: (Boolean) -> Unit,
    onUpdateQuickNote: (String) -> Unit,
    onCycleArtwork: () -> Unit,
    onUpdateDailyQuote: (String) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onDismissDefaultLauncherPrompt: () -> Unit,
    mathResult: String? = null,
    onSearchQueryChange: (String) -> Unit = {},
    onWebSearch: (String) -> Unit = {},
    onMapsSearch: (String) -> Unit = {},
    onDialNumber: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var containerWidthPx by remember { mutableFloatStateOf(1080f) }
    var showQuoteEditor by remember { mutableStateOf(false) }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val parallaxOffset = (pagerState.currentPage - 1) + pagerState.currentPageOffsetFraction

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerWidthPx = it.width.toFloat().coerceAtLeast(1f) }
    ) {
        WallpaperBackdrop(
            config = config,
            parallaxProgress = parallaxOffset,
            extraBlurDp = extraBlurDp
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + 6.dp, bottom = navBottom + 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
                onOpenLockScreen = onOpenLockScreen,
                onOpenSpotlight = onOpenSpotlight
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                val pageModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (config.animationsEnabled) {
                            val scale = 1f - (pageOffset.coerceIn(0f, 1f) * 0.06f)
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - (pageOffset.coerceIn(0f, 1f) * 0.25f)
                        }
                    }

                Box(modifier = pageModifier, contentAlignment = Alignment.TopCenter) {
                    when (page) {
                        0 -> SmartGlanceWidgetsPage(
                            uiState = uiState,
                            onToggleTimer = onToggleTimer,
                            onResetTimer = onResetTimer,
                            onUpdateQuickNote = onUpdateQuickNote,
                            onOpenControlCenter = onOpenControlCenter,
                            onOpenStudio = { onOpenStudio(StudioTab.WIDGETS) },
                            onOpenCamera = onOpenCamera,
                            onOpenSystemSettings = onOpenSystemSettings
                        )
                        1 -> MainHomePage(
                            uiState = uiState,
                            containerWidthPx = containerWidthPx,
                            onLaunchApp = onLaunchApp,
                            onLongPressApp = onLongPressApp,
                            onUnpinHomeApp = onUnpinHomeApp,
                            onOpenFolder = onOpenFolder,
                            onOpenDrawer = onOpenDrawer,
                            onOpenControlCenter = onOpenControlCenter,
                            onOpenStudio = { tab -> onOpenStudio(tab) },
                            onOpenAddWidget = onOpenAddWidget,
                            onRemoveCustomWidget = onRemoveCustomWidget,
                            onTriggerDoubleTap = onTriggerDoubleTap,
                            onTriggerSwipeDown = onTriggerSwipeDown,
                            onToggleEditMode = onToggleHomeEditMode,
                            onJumpToGlance = { scope.launch { pagerState.animateScrollToPage(0) } },
                            onCycleArtwork = onCycleArtwork,
                            onEditQuote = { showQuoteEditor = true },
                            onRequestDefaultLauncher = onRequestDefaultLauncher,
                            onDismissDefaultLauncherPrompt = onDismissDefaultLauncherPrompt
                        )
                        2 -> AppLibraryPage(
                            uiState = uiState,
                            mathResult = mathResult,
                            onQueryChange = onSearchQueryChange,
                            onLaunchApp = onLaunchApp,
                            onLongPressApp = onLongPressApp,
                            onOpenCategory = onOpenDrawerCategory,
                            onOpenAllApps = onOpenDrawer,
                            onWebSearch = onWebSearch,
                            onMapsSearch = onMapsSearch,
                            onDialNumber = onDialNumber,
                            onClearRecentSearches = onClearRecentSearches
                        )
                    }
                }
            }

            // Bottom Page Dots + iOS 26 Floating Liquid Glass Dock (Smart search moved to App Library)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.22f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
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
                                    else Color.White.copy(alpha = 0.48f)
                                )
                                .clickable {
                                    scope.launch {
                                        if (config.animationsEnabled) pagerState.animateScrollToPage(idx)
                                        else pagerState.scrollToPage(idx)
                                    }
                                }
                                .testTag("home_page_dot_${pageLabels[idx].lowercase()}")
                        )
                    }
                }

                // Floating Liquid Glass Dock (iOS 26 style with 2x2 App Library folder tile!)
                if (config.showDock) {
                    val appMap = remember(uiState.allApps) { uiState.allApps.associateBy { it.packageName } }
                    val dockApps = config.dockPackages
                        .filter { it !in config.hiddenPackages }
                        .mapNotNull { appMap[it] }
                        .take(4)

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

                            // Signature iOS 26 Dock 2x2 App Library Mini-Folder
                            DockAppLibraryTile(
                                config = config,
                                onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                                onLongClick = onOpenDrawer
                            )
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

        if (showQuoteEditor) {
            QuoteEditDialog(
                currentQuote = config.dailyQuote,
                onSave = {
                    onUpdateDailyQuote(it)
                    showQuoteEditor = false
                },
                onDismiss = { showQuoteEditor = false }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockAppLibraryTile(
    config: LauncherConfig,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val shape = resolveIconShape(config.iconShape)
    val iconSize = config.iconSize.sizeDp.dp
    Box(
        modifier = Modifier
            .padding(vertical = 5.dp, horizontal = 4.dp)
            .size(iconSize)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.42f), shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(8.dp)
            .testTag("dock_app_library_tile"),
        contentAlignment = Alignment.Center
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MiniFolderDot(MaterialTheme.colorScheme.primary)
                MiniFolderDot(Color.White.copy(alpha = 0.85f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MiniFolderDot(Color.White.copy(alpha = 0.7f))
                MiniFolderDot(MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
private fun MiniFolderDot(color: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(color)
    )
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
    onOpenLockScreen: () -> Unit,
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

        if (!uiState.isIslandExpanded) {
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.25f))
                        .border(0.7.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .clickable { onOpenLockScreen() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("top_lock_screen_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Lock Screen",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Row(
                    modifier = Modifier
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
}

@Composable
private fun MainHomePage(
    uiState: LauncherUiState,
    containerWidthPx: Float,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onUnpinHomeApp: (AppEntry) -> Unit,
    onOpenFolder: (HomeFolder) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenStudio: (StudioTab) -> Unit,
    onOpenAddWidget: (CustomPhotoWidget?) -> Unit,
    onRemoveCustomWidget: (String) -> Unit,
    onTriggerDoubleTap: () -> Unit,
    onTriggerSwipeDown: () -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
    onJumpToGlance: () -> Unit,
    onCycleArtwork: () -> Unit,
    onEditQuote: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onDismissDefaultLauncherPrompt: () -> Unit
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
    val dateFmt = remember { SimpleDateFormat("EEE, MMMM d", Locale.getDefault()) }

    val appMap = remember(uiState.allApps) { uiState.allApps.associateBy { it.packageName } }
    val resolvedFolders = remember(config.homeFolders, config.hiddenPackages, appMap) {
        config.homeFolders.mapNotNull { folder ->
            val appsInFolder = folder.packages
                .filter { it !in config.hiddenPackages }
                .mapNotNull { appMap[it] }
            if (appsInFolder.isEmpty()) null else folder to appsInFolder
        }
    }
    val folderPkgSet = remember(resolvedFolders) {
        resolvedFolders.flatMap { (_, list) -> list.map { it.packageName } }.toSet()
    }
    val pinnedApps = remember(config.pinnedHomePackages, config.hiddenPackages, folderPkgSet, appMap) {
        config.pinnedHomePackages
            .filter { it !in config.hiddenPackages && it !in folderPkgSet }
            .mapNotNull { appMap[it] }
    }

    var accumulatedVerticalDrag by remember { mutableFloatStateOf(0f) }
    var dragStartX by remember { mutableFloatStateOf(0f) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(config.gridColumns),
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
                            accumulatedVerticalDrag < -95f -> onOpenDrawer()
                            accumulatedVerticalDrag > 95f -> {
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
            .padding(horizontal = 18.dp)
            .testTag("home_pinned_grid"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp)
    ) {
        // Hero Depth Clock + At-A-Glance + Default Launcher Prompt + Aesthetic Widgets
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val clockFont = when (config.clockStyle) {
                    ClockStyle.RENAISSANCE_ITALIC -> CormorantGaramondFamily
                    ClockStyle.EDITORIAL_SERIF -> PlayfairDisplayFamily
                    ClockStyle.MODERN_GEOMETRIC -> PlusJakartaSansFamily
                    ClockStyle.BOLD_EXPRESSIVE -> SpaceGroteskFamily
                }
                val clockWeight = when (config.clockStyle) {
                    ClockStyle.RENAISSANCE_ITALIC, ClockStyle.EDITORIAL_SERIF, ClockStyle.BOLD_EXPRESSIVE -> FontWeight.Bold
                    ClockStyle.MODERN_GEOMETRIC -> FontWeight.SemiBold
                }

                Text(
                    text = timeFmt.format(now),
                    style = TextStyle(
                        fontFamily = clockFont,
                        fontWeight = clockWeight,
                        fontStyle = if (config.clockStyle == ClockStyle.RENAISSANCE_ITALIC) FontStyle.Italic else FontStyle.Normal,
                        fontSize = 68.sp,
                        letterSpacing = (-2).sp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White,
                                Color.White.copy(alpha = 0.94f),
                                MaterialTheme.colorScheme.primary
                            )
                        ),
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.28f),
                            offset = Offset(0f, 6f),
                            blurRadius = 18f
                        )
                    ),
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onOpenStudio(StudioTab.CLOCK_ISLAND) }
                        .testTag("home_hero_clock")
                )

                Spacer(modifier = Modifier.height(4.dp))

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
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text(dateFmt.format(now), style = MaterialTheme.typography.labelLarge, color = Color.White)
                        Text("•", color = Color.White.copy(alpha = 0.5f))
                        Text("${uiState.telemetry.batteryPercent}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("•", color = Color.White.copy(alpha = 0.5f))
                        Text(config.activeFocusMode.title, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                    }
                }

                AnimatedVisibility(
                    visible = !uiState.isDefaultLauncher && !uiState.defaultLauncherPromptDismissed,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        glassIntensity = 0.82f,
                        specularBorders = true,
                        blendPreset = config.blendPreset,
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .fillMaxWidth()
                            .clickable { onRequestDefaultLauncher() }
                            .testTag("home_set_default_launcher_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Home, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Set Aether as Default Home", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                Text("Tap to replace your original phone launcher", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                            }
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss default launcher prompt",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { onDismissDefaultLauncherPrompt() }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = uiState.isHomeEditMode,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier.padding(top = 10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        LiquidGlassSurface(
                            shape = CircleShape,
                            glassIntensity = 0.85f,
                            specularBorders = true,
                            blendPreset = config.blendPreset
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { onOpenAddWidget(null) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.testTag("home_edit_add_widget")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, "Add Widget", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                        Text("+ Widget", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Surface(
                                    onClick = { onOpenStudio(StudioTab.GLASS_WALL) },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier.testTag("home_edit_wallpaper")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Wallpaper, "Change Wallpaper", tint = Color.White, modifier = Modifier.size(15.dp))
                                        Text("Wallpaper", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                    }
                                }
                                Surface(
                                    onClick = { onToggleEditMode(false) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("home_edit_done")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, "Done editing", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                                        Text("Done", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                HomeAestheticWidgetsSection(
                    config = config,
                    telemetry = uiState.telemetry,
                    onCycleArtwork = onCycleArtwork,
                    onOpenStudioWidgets = { onOpenStudio(StudioTab.WIDGETS) },
                    onEditQuote = onEditQuote
                )
            }
        }

        // User-added Custom Photo Widgets
        if (config.customWidgets.isNotEmpty()) {
            items(
                items = config.customWidgets,
                key = { "custom_widget_${it.id}" },
                span = { widget ->
                    val spanCols = when (widget.sizeSpan) {
                        WidgetSizeSpan.COMPACT_1X1 -> (config.gridColumns / 2).coerceAtLeast(1)
                        WidgetSizeSpan.WIDE_2X1, WidgetSizeSpan.FEATURED_2X2 -> config.gridColumns
                    }
                    GridItemSpan(spanCols)
                }
            ) { widget ->
                val widgetHeight = when (widget.sizeSpan) {
                    WidgetSizeSpan.COMPACT_1X1 -> 148.dp
                    WidgetSizeSpan.WIDE_2X1 -> 126.dp
                    WidgetSizeSpan.FEATURED_2X2 -> 212.dp
                }
                CustomPhotoWidgetCard(
                    widget = widget,
                    isEditMode = uiState.isHomeEditMode,
                    onClick = { onOpenAddWidget(widget) },
                    onRemove = { onRemoveCustomWidget(widget.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(widgetHeight)
                        .animateItem()
                )
            }
        }

        if (uiState.isHomeEditMode) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    glassIntensity = config.glassIntensity,
                    specularBorders = true,
                    blendPreset = config.blendPreset,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAddWidget(null) }
                        .testTag("home_quick_add_widget_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Custom Image Widget",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Aether Hub tile (opens Aether visual & launcher controls)
        item(key = "aether_hub_tile") {
            AetherHubTile(
                config = config,
                onClick = { onOpenStudio(StudioTab.PRESETS) },
                modifier = if (config.animationsEnabled) Modifier.animateItem() else Modifier
            )
        }

        // iOS-Style Smart Folders on Home (Google, Communications, Media, etc.)
        if (resolvedFolders.isNotEmpty()) {
            items(
                items = resolvedFolders,
                key = { (folder, _) -> "folder_${folder.id}" }
            ) { (folder, folderApps) ->
                HomeFolderTile(
                    folder = folder,
                    folderApps = folderApps,
                    appIcons = uiState.appIcons,
                    config = config,
                    isEditMode = uiState.isHomeEditMode,
                    onClick = { onOpenFolder(folder) },
                    onLongClick = { onOpenFolder(folder) },
                    modifier = if (config.animationsEnabled) Modifier.animateItem() else Modifier
                )
            }
        }

        // All Standalone Apps on Home Screen (iOS-style)
        if (pinnedApps.isNotEmpty()) {
            items(pinnedApps, key = { it.packageName }) { app ->
                AppIconTile(
                    app = app,
                    iconBitmap = uiState.appIcons[app.packageName],
                    config = config,
                    isEditMode = uiState.isHomeEditMode,
                    onRemoveFromHome = { onUnpinHomeApp(app) },
                    onClick = { onLaunchApp(app) },
                    onLongClick = { onLongPressApp(app) },
                    modifier = if (config.animationsEnabled) Modifier.animateItem() else Modifier
                )
            }
        }
    }
}

@Composable
private fun QuoteEditDialog(
    currentQuote: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(currentQuote) { mutableStateOf(currentQuote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Daily Quote") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Quote or affirmation") },
                maxLines = 3
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.ifBlank { "Happy Every Day — Live in your own confidence" }) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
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
                    Text("Smart Glance", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "${config.activeFocusMode.title} • ${config.activeFocusMode.tagline}",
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
                        Text(telemetry.networkLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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
                        Text(String.format("%02d:%02d", m, s), style = MaterialTheme.typography.displayMedium, color = Color.White)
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
                            Icon(if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Toggle Focus Timer")
                        }
                        FilledTonalIconButton(
                            onClick = onResetTimer,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, "Reset Timer")
                        }
                    }
                }
            }
        }

        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlanceActionTile(Icons.Rounded.Tune, "Controls", onOpenControlCenter, config, Modifier.weight(1f))
                GlanceActionTile(Icons.Rounded.CameraAlt, "Camera", onOpenCamera, config, Modifier.weight(1f))
                GlanceActionTile(Icons.Rounded.DashboardCustomize, "Studio", onOpenStudio, config, Modifier.weight(1f))
                GlanceActionTile(Icons.Rounded.Settings, "System", { onOpenSystemSettings(Settings.ACTION_SETTINGS) }, config, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GlanceActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    config: LauncherConfig,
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
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppLibraryPage(
    uiState: LauncherUiState,
    mathResult: String?,
    onQueryChange: (String) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenCategory: (AppCategory) -> Unit,
    onOpenAllApps: () -> Unit,
    onWebSearch: (String) -> Unit,
    onMapsSearch: (String) -> Unit,
    onDialNumber: (String) -> Unit,
    onClearRecentSearches: () -> Unit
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

    val matchingApps = remember(visibleApps, config.appLaunchCounts, uiState.searchQuery) {
        val sortedByUsage = visibleApps.sortedWith(
            compareByDescending<AppEntry> { config.appLaunchCounts[it.packageName] ?: 0 }
                .thenBy { it.displayName.lowercase() }
        )
        if (uiState.searchQuery.isBlank()) {
            sortedByUsage
        } else {
            val q = uiState.searchQuery.trim()
            sortedByUsage.filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    it.category.title.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }.sortedByDescending {
                it.displayName.startsWith(q, ignoreCase = true)
            }
        }
    }

    val isPhoneNumberQuery = remember(uiState.searchQuery) {
        val trimmed = uiState.searchQuery.trim()
        val digitCount = trimmed.count { it.isDigit() }
        digitCount >= 3 && trimmed.all { it.isDigit() || it in "+- ()" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 18.dp)
            .testTag("app_library_page"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("App Library", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    "${visibleApps.size} apps • Smart Search & Categories",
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

        // Smart Search moved directly inside App Library!
        LiquidGlassSurface(
            shape = CircleShape,
            glassIntensity = config.glassIntensity,
            specularBorders = config.specularBorders,
            blendPreset = config.blendPreset,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_library_smart_search")
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        "Smart search — apps, math, units & web",
                        color = Color.White.copy(alpha = 0.72f)
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = "Smart search", tint = MaterialTheme.colorScheme.primary)
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = Color.White)
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (uiState.searchQuery.isBlank()) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                if (config.recentSearches.isNotEmpty()) {
                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            glassIntensity = config.glassIntensity,
                            specularBorders = config.specularBorders,
                            blendPreset = config.blendPreset,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Text("Recent Searches", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    }
                                    TextButton(onClick = onClearRecentSearches) {
                                        Text("Clear", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    config.recentSearches.forEach { term ->
                                        AssistChip(
                                            onClick = { onQueryChange(term) },
                                            label = { Text(term, color = Color.White) },
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = Color.White.copy(alpha = 0.12f)
                                            ),
                                            shape = CircleShape
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val folderRows = grouped.chunked(2)
                items(folderRows.size) { rowIdx ->
                    val pair = folderRows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { (category, apps) ->
                            Box(modifier = Modifier.weight(1f)) {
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
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                if (mathResult != null) {
                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            glassIntensity = config.glassIntensity,
                            specularBorders = config.specularBorders,
                            blendPreset = config.blendPreset,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Calculate, null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Column {
                                    Text(uiState.searchQuery, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
                                    Text("= $mathResult", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                if (matchingApps.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "MATCHING APPS (${matchingApps.size})",
                                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            matchingApps.take(24).chunked(4).forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowApps.forEach { app ->
                                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                            AppIconTile(
                                                app = app,
                                                iconBitmap = uiState.appIcons[app.packageName],
                                                config = config.copy(showAppLabels = true),
                                                onClick = { onLaunchApp(app) },
                                                onLongClick = { onLongPressApp(app) }
                                            )
                                        }
                                    }
                                    repeat(4 - rowApps.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                if (isPhoneNumberQuery) {
                    item {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            glassIntensity = config.glassIntensity,
                            specularBorders = config.specularBorders,
                            blendPreset = config.blendPreset,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDialNumber(uiState.searchQuery.trim()) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Phone, null, tint = MaterialTheme.colorScheme.primary)
                                Text("Call ${uiState.searchQuery.trim()}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                        }
                    }
                }

                item {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        glassIntensity = config.glassIntensity,
                        specularBorders = config.specularBorders,
                        blendPreset = config.blendPreset,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onWebSearch(uiState.searchQuery) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Public, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Search web for \"${uiState.searchQuery}\"", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    }
                }

                item {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        glassIntensity = config.glassIntensity,
                        specularBorders = config.specularBorders,
                        blendPreset = config.blendPreset,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMapsSearch(uiState.searchQuery) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Map, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Find \"${uiState.searchQuery}\" in Maps", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    }
                }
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
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                Text("${apps.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }

            val topPair = apps.take(2)
            val third = apps.getOrNull(2)
            val remaining = apps.drop(3)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    topPair.forEach { app ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            AppIconTile(
                                app = app,
                                iconBitmap = uiState.appIcons[app.packageName],
                                config = config.copy(iconSize = IconSizeOption.COMPACT),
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
                                config = config.copy(iconSize = IconSizeOption.COMPACT),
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
                            Text("+${remaining.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        } else if (remaining.size == 1) {
                            val lastApp = remaining.first()
                            AppIconTile(
                                app = lastApp,
                                iconBitmap = uiState.appIcons[lastApp.packageName],
                                config = config.copy(iconSize = IconSizeOption.COMPACT),
                                showLabel = false,
                                onClick = { onLaunchApp(lastApp) },
                                onLongClick = { onLongPressApp(lastApp) }
                            )
                        } else {
                            Icon(Icons.Rounded.Apps, "View folder", tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
