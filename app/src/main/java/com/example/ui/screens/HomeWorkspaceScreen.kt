package com.example.ui.screens

import android.appwidget.AppWidgetHost
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.ClockColorStyle
import com.example.model.ClockStyle
import com.example.model.CustomPhotoWidget
import com.example.model.HomeFolder
import com.example.model.HomeGridItem
import com.example.model.HomeLayoutPacker
import com.example.model.HomePageContent
import com.example.model.LauncherConfig
import com.example.model.LauncherUiState
import com.example.model.PhotoWidgetFrameStyle
import com.example.model.PlacedGridContent
import com.example.model.StudioTab
import com.example.ui.components.AetherHubTile
import com.example.ui.components.AppIconTile
import com.example.ui.components.ArtFramePhotoWidget
import com.example.ui.components.BatteryRingWidget
import com.example.ui.components.CustomPhotoWidgetCard
import com.example.ui.components.HomeAestheticWidgetsSection
import com.example.ui.components.HomeFolderTile
import com.example.ui.components.HostedAppWidgetCard
import com.example.ui.components.LargeHomeFolderTile
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.resolveIconShape
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWorkspaceScreen(
    uiState: LauncherUiState,
    appWidgetHost: AppWidgetHost? = null,
    extraBlurDp: Dp = 0.dp,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onUnpinHomeApp: (AppEntry) -> Unit,
    onOpenFolder: (HomeFolder) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleMedia: () -> Unit,
    onSkipMedia: () -> Unit,
    onPreviousMedia: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenControlCenter: () -> Unit,
    onOpenStudio: (StudioTab) -> Unit,
    onOpenHomeCustomize: () -> Unit,
    onOpenAddWidget: (CustomPhotoWidget?, Int) -> Unit,
    onOpenCreateFolder: () -> Unit = {},
    onCreateNewHomePage: (Boolean, Int) -> Unit,
    onDeleteHomePage: (Int) -> Unit,
    onConsumeRequestedHomeSubPage: () -> Unit,
    onHomePagesCountChanged: (Int) -> Unit,
    onOccupiedAppPagesChanged: (Set<Int>) -> Unit = {},
    onUpdateWidgetInline: (CustomPhotoWidget) -> Unit,
    onRemoveCustomWidget: (String) -> Unit,
    onRemoveHostedWidget: (Int) -> Unit,
    onMoveCustomWidget: (String, Int) -> Unit = { _, _ -> },
    onMoveHostedWidget: (Int, Int) -> Unit = { _, _ -> },
    onMoveFolder: (String, Int) -> Unit = { _, _ -> },
    onDeleteFolder: (String) -> Unit = {},
    onMoveHomeApp: (String, Int) -> Unit = { _, _ -> },
    onSelectEditItem: (String?) -> Unit = {},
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
    val scope = rememberCoroutineScope()
    var containerWidthPx by remember { mutableFloatStateOf(1080f) }
    var availablePagerHeightDp by remember { mutableFloatStateOf(620f) }
    var showQuoteEditor by remember { mutableStateOf(false) }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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

    val allOrderedHomeItems = remember(resolvedFolders, pinnedApps) {
        buildList<HomeGridItem> {
            add(HomeGridItem.AetherHub)
            resolvedFolders.forEach { (folder, apps) ->
                add(HomeGridItem.FolderItem(folder, apps))
            }
            pinnedApps.forEach { app ->
                add(HomeGridItem.AppItem(app))
            }
        }
    }

    val showDefaultBanner = !uiState.isDefaultLauncher && !uiState.defaultLauncherPromptDismissed
    val packedHomePages = remember(
        config.gridColumns,
        config.iconCustomSizeDp,
        config.showAppLabels,
        config.showHomeSearchBar,
        config.showHomeClock,
        config.homeClockSizeSp,
        config.showAtAGlancePill,
        config.showHomeWidgets,
        config.homeWidgetPreset,
        config.customWidgets,
        config.hostedAppWidgets,
        allOrderedHomeItems,
        availablePagerHeightDp,
        showDefaultBanner,
        uiState.isHomeEditMode,
        uiState.transientBlankPageIndex
    ) {
        HomeLayoutPacker.packHomePages(
            config = config,
            allOrderedItems = allOrderedHomeItems,
            availableHeightDp = availablePagerHeightDp,
            showDefaultLauncherBanner = showDefaultBanner,
            isEditMode = uiState.isHomeEditMode,
            transientBlankPageIndex = uiState.transientBlankPageIndex
        )
    }

    LaunchedEffect(packedHomePages) {
        onHomePagesCountChanged(packedHomePages.size)
        onOccupiedAppPagesChanged(
            packedHomePages.filter { it.items.isNotEmpty() }.map { it.pageIndex }.toSet()
        )
    }

    val totalPagerCount = 1 + packedHomePages.size + 1
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPagerCount })
    val currentPage by remember { derivedStateOf { pagerState.currentPage } }

    LaunchedEffect(uiState.requestedHomeSubPage, packedHomePages.size) {
        val targetSub = uiState.requestedHomeSubPage ?: return@LaunchedEffect
        val targetPagerIndex = if (targetSub >= packedHomePages.size) {
            totalPagerCount - 1
        } else {
            (1 + targetSub).coerceIn(1, totalPagerCount - 2)
        }
        if (config.animationsEnabled) {
            pagerState.animateScrollToPage(targetPagerIndex)
        } else {
            pagerState.scrollToPage(targetPagerIndex)
        }
        onConsumeRequestedHomeSubPage()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerWidthPx = it.width.toFloat().coerceAtLeast(1f) }
    ) {
        WallpaperBackdrop(
            config = config,
            parallaxProvider = { (pagerState.currentPage - 1) + pagerState.currentPageOffsetFraction },
            extraBlurDp = extraBlurDp
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + 6.dp, bottom = navBottom + 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val measuredHeight = maxHeight.value
                LaunchedEffect(measuredHeight) {
                    if (measuredHeight > 120f) {
                        availablePagerHeightDp = measuredHeight
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 2,
                    key = { page ->
                        when {
                            page == 0 -> "today_view"
                            page in 1..packedHomePages.size -> "home_${page - 1}"
                            else -> "library"
                        }
                    },
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapAnimationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val pageModifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (config.animationsEnabled) {
                                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                    .absoluteValue
                                    .coerceIn(0f, 1f)
                                val scale = 1f - (pageOffset * 0.05f)
                                scaleX = scale
                                scaleY = scale
                                alpha = 1f - (pageOffset * 0.22f)
                            }
                        }

                    Box(modifier = pageModifier, contentAlignment = Alignment.TopCenter) {
                        when {
                            page == 0 -> IosTodayViewPage(
                                uiState = uiState,
                                onOpenSearch = onOpenSearch,
                                onCycleArtwork = onCycleArtwork,
                                onOpenAddWidget = { onOpenAddWidget(null, 0) },
                                onOpenStudio = { onOpenStudio(StudioTab.WIDGETS) }
                            )

                            page in 1..packedHomePages.size -> {
                                val homeContent = packedHomePages[page - 1]
                                MainHomePage(
                                    uiState = uiState,
                                    appWidgetHost = appWidgetHost,
                                    pageContent = homeContent,
                                    containerWidthPx = containerWidthPx,
                                    onLaunchApp = onLaunchApp,
                                    onLongPressApp = onLongPressApp,
                                    onUnpinHomeApp = onUnpinHomeApp,
                                    onOpenFolder = onOpenFolder,
                                    onOpenControlCenter = onOpenControlCenter,
                                    onOpenStudio = { tab -> onOpenStudio(tab) },
                                    onOpenHomeCustomize = onOpenHomeCustomize,
                                    onOpenAddWidget = { existing -> onOpenAddWidget(existing, homeContent.pageIndex) },
                                    onOpenCreateFolder = onOpenCreateFolder,
                                    onCreateNewWidgetPage = {
                                        onCreateNewHomePage(true, packedHomePages.size)
                                    },
                                    onDeleteHomePage = { onDeleteHomePage(homeContent.pageIndex) },
                                    onUpdateWidgetInline = onUpdateWidgetInline,
                                    onRemoveCustomWidget = onRemoveCustomWidget,
                                    onRemoveHostedWidget = onRemoveHostedWidget,
                                    onMoveCustomWidget = onMoveCustomWidget,
                                    onMoveHostedWidget = onMoveHostedWidget,
                                    onMoveFolder = onMoveFolder,
                                    onDeleteFolder = onDeleteFolder,
                                    onMoveHomeApp = onMoveHomeApp,
                                    onSelectEditItem = onSelectEditItem,
                                    onToggleMedia = onToggleMedia,
                                    onSkipMedia = onSkipMedia,
                                    onPreviousMedia = onPreviousMedia,
                                    onTriggerDoubleTap = onTriggerDoubleTap,
                                    onTriggerSwipeDown = onTriggerSwipeDown,
                                    onToggleEditMode = onToggleHomeEditMode,
                                    onJumpToGlance = { scope.launch { pagerState.animateScrollToPage(0) } },
                                    onCycleArtwork = onCycleArtwork,
                                    onEditQuote = { showQuoteEditor = true },
                                    onRequestDefaultLauncher = onRequestDefaultLauncher,
                                    onDismissDefaultLauncherPrompt = onDismissDefaultLauncherPrompt
                                )
                            }

                            else -> AppLibraryPage(
                                uiState = uiState,
                                mathResult = mathResult,
                                onQueryChange = onSearchQueryChange,
                                onLaunchApp = onLaunchApp,
                                onLongPressApp = onLongPressApp,
                                onWebSearch = onWebSearch,
                                onMapsSearch = onMapsSearch,
                                onDialNumber = onDialNumber,
                                onClearRecentSearches = onClearRecentSearches
                            )
                        }
                    }
                }
            }

            // Bottom Dynamic Page Dots + Optional Search Pill + iOS 26 Floating Liquid Glass Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (config.showHomeSearchBar && currentPage in 1..packedHomePages.size) {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        glassIntensity = config.glassIntensity,
                        specularBorders = config.specularBorders,
                        blendPreset = config.blendPreset,
                        modifier = Modifier
                            .clickable { onOpenSearch() }
                            .testTag("home_bottom_search_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.24f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (idx in 0 until totalPagerCount) {
                        val selected = currentPage == idx
                        val tag = when {
                            idx == 0 -> "today"
                            idx in 1..packedHomePages.size -> "home_$idx"
                            else -> "library"
                        }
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
                                .testTag("home_page_dot_$tag")
                        )
                    }
                }

                if (config.showDock) {
                    val dockLimit = config.dockIconCount.coerceIn(3, 5)
                    val dockApps = remember(
                        config.dockPackages,
                        config.hiddenPackages,
                        dockLimit,
                        appMap
                    ) {
                        config.dockPackages
                            .filter { it !in config.hiddenPackages }
                            .mapNotNull { appMap[it] }
                            .take(dockLimit)
                    }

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
                                    notificationCount = uiState.liveActivity.notificationCounts[app.packageName] ?: 0,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) }
                                )
                            }

                            if (config.showDockLibraryTile) {
                                DockAppLibraryTile(
                                    config = config,
                                    onClick = {
                                        scope.launch {
                                            if (config.animationsEnabled) pagerState.animateScrollToPage(totalPagerCount - 1)
                                            else pagerState.scrollToPage(totalPagerCount - 1)
                                        }
                                    },
                                    onLongClick = {
                                        scope.launch {
                                            if (config.animationsEnabled) pagerState.animateScrollToPage(totalPagerCount - 1)
                                            else pagerState.scrollToPage(totalPagerCount - 1)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (config.dockFloatingGlass) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(config.glassCornerRadiusDp.coerceIn(16f, 36f).dp),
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
    val shape = remember(config.iconShape, config.iconCornerRadiusFraction) {
        resolveIconShape(config.iconShape, config.iconCornerRadiusFraction)
    }
    val iconSize = config.iconCustomSizeDp.coerceIn(44f, 64f).dp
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
private fun MainHomePage(
    uiState: LauncherUiState,
    appWidgetHost: AppWidgetHost?,
    pageContent: HomePageContent,
    containerWidthPx: Float,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onUnpinHomeApp: (AppEntry) -> Unit,
    onOpenFolder: (HomeFolder) -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenStudio: (StudioTab) -> Unit,
    onOpenHomeCustomize: () -> Unit,
    onOpenAddWidget: (CustomPhotoWidget?) -> Unit,
    onOpenCreateFolder: () -> Unit,
    onCreateNewWidgetPage: () -> Unit,
    onDeleteHomePage: () -> Unit,
    onUpdateWidgetInline: (CustomPhotoWidget) -> Unit,
    onRemoveCustomWidget: (String) -> Unit,
    onRemoveHostedWidget: (Int) -> Unit,
    onMoveCustomWidget: (String, Int) -> Unit,
    onMoveHostedWidget: (Int, Int) -> Unit,
    onMoveFolder: (String, Int) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onMoveHomeApp: (String, Int) -> Unit,
    onSelectEditItem: (String?) -> Unit,
    onToggleMedia: () -> Unit,
    onSkipMedia: () -> Unit,
    onPreviousMedia: () -> Unit,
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
    val timeFmt = remember(config.use24HourClock) {
        SimpleDateFormat(if (config.use24HourClock) "HH:mm" else "h:mm", Locale.getDefault())
    }
    val dateFmt = remember { SimpleDateFormat("EEE, MMMM d", Locale.getDefault()) }
    var timeText by remember(config.use24HourClock) { mutableStateOf(timeFmt.format(Date())) }
    var dateText by remember { mutableStateOf(dateFmt.format(Date())) }
    LaunchedEffect(config.showHomeClock, config.showAtAGlancePill, config.use24HourClock) {
        if (!config.showHomeClock && !config.showAtAGlancePill) return@LaunchedEffect
        while (true) {
            val d = Date()
            val nextTime = timeFmt.format(d)
            val nextDate = dateFmt.format(d)
            if (nextTime != timeText) timeText = nextTime
            if (nextDate != dateText) dateText = nextDate
            val delayMs = (60_000L - (System.currentTimeMillis() % 60_000L)).coerceIn(1_000L, 60_000L)
            delay(delayMs)
        }
    }

    var accumulatedVerticalDrag by remember { mutableFloatStateOf(0f) }
    var dragStartX by remember { mutableFloatStateOf(0f) }

    val isCurrentPageEmpty = pageContent.pageIndex > 0 && pageContent.placements.isEmpty()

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
                        if (accumulatedVerticalDrag > 95f) {
                            if (dragStartX > containerWidthPx * 0.58f) {
                                onOpenControlCenter()
                            } else {
                                onTriggerSwipeDown()
                            }
                        }
                        accumulatedVerticalDrag = 0f
                    }
                )
            }
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("home_pinned_grid"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (pageContent.showClockAndWidgets) {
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
            val primaryColor = MaterialTheme.colorScheme.primary
            val secondaryColor = MaterialTheme.colorScheme.secondary
            val clockBrush = remember(
                config.clockColorStyle,
                config.customAccentColor,
                primaryColor,
                secondaryColor
            ) {
                when (config.clockColorStyle) {
                    ClockColorStyle.GRADIENT_ACCENT -> Brush.verticalGradient(
                        colors = listOf(Color.White, Color.White.copy(alpha = 0.94f), primaryColor)
                    )
                    ClockColorStyle.PURE_WHITE -> Brush.verticalGradient(colors = listOf(Color.White, Color.White))
                    ClockColorStyle.LIQUID_GLASS -> Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.45f))
                    )
                    ClockColorStyle.VINTAGE_GOLD -> Brush.verticalGradient(
                        colors = listOf(Color(0xFFF6E6C9), Color(0xFFD4A85E))
                    )
                    ClockColorStyle.CUSTOM_TINT -> Brush.verticalGradient(
                        colors = listOf(
                            config.customAccentColor?.let { Color(it) } ?: primaryColor,
                            secondaryColor
                        )
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (config.showHomeClock) {
                    Text(
                        text = timeText,
                        style = TextStyle(
                            fontFamily = clockFont,
                            fontWeight = clockWeight,
                            fontStyle = if (config.clockStyle == ClockStyle.RENAISSANCE_ITALIC) FontStyle.Italic else FontStyle.Normal,
                            fontSize = config.homeClockSizeSp.coerceIn(36f, 86f).sp,
                            letterSpacing = (-2).sp,
                            brush = clockBrush,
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
                            ) { onOpenStudio(StudioTab.CLOCK_LOCK) }
                            .testTag("home_hero_clock")
                    )
                }

                if (config.showAtAGlancePill) {
                    Spacer(modifier = Modifier.height(2.dp))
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
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Text(dateText, style = MaterialTheme.typography.labelLarge, color = Color.White)
                            Text("•", color = Color.White.copy(alpha = 0.5f))
                            Text("${uiState.telemetry.batteryPercent}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text("•", color = Color.White.copy(alpha = 0.5f))
                            Text(config.activeFocusMode.title, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                        }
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
                            .padding(top = 6.dp)
                            .fillMaxWidth()
                            .clickable { onRequestDefaultLauncher() }
                            .testTag("home_set_default_launcher_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Home, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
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
            }
        }

        // Home Edit Mode Floating Pill (+ Widget, + Folder, Customize, + Page, Wall, Del Page, Done)
        AnimatedVisibility(
            visible = uiState.isHomeEditMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    glassIntensity = 0.85f,
                    specularBorders = true,
                    blendPreset = config.blendPreset
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                            onClick = onOpenCreateFolder,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("home_edit_new_folder")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.CreateNewFolder, "New Folder", tint = Color.White, modifier = Modifier.size(15.dp))
                                Text("+ Folder", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                        Surface(
                            onClick = onOpenHomeCustomize,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("home_edit_customize")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Palette, "Customize Home", tint = Color.White, modifier = Modifier.size(15.dp))
                                Text("Customize", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                        Surface(
                            onClick = onCreateNewWidgetPage,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("home_edit_new_page")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.AddToHomeScreen, "New Page", tint = Color.White, modifier = Modifier.size(15.dp))
                                Text("+ Page", style = MaterialTheme.typography.labelMedium, color = Color.White)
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
                                Text("Wall", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                        if (isCurrentPageEmpty) {
                            Surface(
                                onClick = onDeleteHomePage,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.testTag("home_edit_delete_page")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete Page", tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(15.dp))
                                    Text("Del Page", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                                }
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

                // Contextual move bar when user taps an app or folder in Edit Mode
                uiState.selectedEditItemKey?.let { key ->
                    val canMove = key.startsWith("app:") || key.startsWith("folder:")
                    if (canMove) {
                        LiquidGlassSurface(
                            shape = CircleShape,
                            glassIntensity = 0.85f,
                            specularBorders = true,
                            blendPreset = config.blendPreset,
                            modifier = Modifier.testTag("home_edit_move_bar")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        if (key.startsWith("app:")) onMoveHomeApp(key.removePrefix("app:"), -1)
                                        else if (key.startsWith("folder:")) onMoveFolder(key.removePrefix("folder:"), -1)
                                    },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier.testTag("edit_move_earlier_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Move earlier", tint = Color.White, modifier = Modifier.size(16.dp))
                                        Text("Earlier", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                                Surface(
                                    onClick = {
                                        if (key.startsWith("app:")) onMoveHomeApp(key.removePrefix("app:"), 1)
                                        else if (key.startsWith("folder:")) onMoveFolder(key.removePrefix("folder:"), 1)
                                    },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier.testTag("edit_move_later_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Later", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Move later", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Surface(
                                    onClick = { onSelectEditItem(null) },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.12f)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Deselect item", tint = Color.White, modifier = Modifier.padding(4.dp).size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pageContent.showClockAndWidgets) {
            HomeAestheticWidgetsSection(
                config = config,
                telemetry = uiState.telemetry,
                onCycleArtwork = onCycleArtwork,
                onOpenStudioWidgets = { onOpenStudio(StudioTab.WIDGETS) },
                onEditQuote = onEditQuote
            )
        }

        if (isCurrentPageEmpty) {
            Spacer(modifier = Modifier.height(24.dp))
            LiquidGlassSurface(
                shape = RoundedCornerShape(config.glassCornerRadiusDp.coerceIn(16f, 32f).dp),
                glassIntensity = config.glassIntensity,
                specularBorders = true,
                blendPreset = config.blendPreset,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAddWidget(null) }
                    .testTag("home_empty_page_add_widget")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                    Text(
                        text = "Page ${pageContent.pageIndex + 1} Widget Canvas",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Tap to add Photos, Clock, Calendar, Weather, Notes, or Android widgets. Empty pages are removed automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    FilledTonalButton(
                        onClick = onDeleteHomePage,
                        modifier = Modifier.testTag("home_empty_page_remove_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Remove Empty Page")
                    }
                }
            }
        } else {
            // Unified 2D Side-by-Side Home Grid (Widgets + Large/Compact Folders + Scattered Apps)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("home_unified_grid")
            ) {
                val cols = pageContent.gridCols.coerceIn(4, 5)
                val rows = (pageContent.placements.maxOfOrNull { it.row + it.rowSpan } ?: 1).coerceAtLeast(1)
                val gap = 10.dp
                val cellWidth = ((maxWidth - gap * (cols - 1)) / cols).coerceAtLeast(48.dp)
                val naturalCellHeight = (cellWidth * 1.16f).coerceIn(76.dp, 108.dp)
                val fitCellHeight = ((maxHeight - gap * (rows - 1)) / rows).coerceAtLeast(66.dp)
                val cellHeight = minOf(naturalCellHeight, fitCellHeight)

                Box(modifier = Modifier.fillMaxSize()) {
                    pageContent.placements.forEach { placed ->
                        key(placed.key) {
                            val xOffset = (cellWidth + gap) * placed.col
                            val yOffset = (cellHeight + gap) * placed.row
                            val itemWidth = cellWidth * placed.colSpan + gap * (placed.colSpan - 1)
                            val itemHeight = cellHeight * placed.rowSpan + gap * (placed.rowSpan - 1)
                            val isSelectedForMove = uiState.isHomeEditMode && uiState.selectedEditItemKey == placed.key

                            Box(
                                modifier = Modifier
                                    .offset(x = xOffset, y = yOffset)
                                    .size(width = itemWidth, height = itemHeight)
                                    .then(
                                        if (isSelectedForMove) {
                                            Modifier
                                                .border(
                                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                                    RoundedCornerShape(22.dp)
                                                )
                                                .padding(2.dp)
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when (val c = placed.content) {
                                    is PlacedGridContent.Widget -> {
                                        CustomPhotoWidgetCard(
                                            widget = c.widget,
                                            isEditMode = uiState.isHomeEditMode,
                                            config = config,
                                            telemetry = uiState.telemetry,
                                            liveActivity = uiState.liveActivity,
                                            timerState = uiState.timerState,
                                            onUpdateWidgetInline = onUpdateWidgetInline,
                                            onToggleMediaPlay = onToggleMedia,
                                            onSkipNext = onSkipMedia,
                                            onSkipPrevious = onPreviousMedia,
                                            onMoveEarlier = { onMoveCustomWidget(c.widget.id, -1) },
                                            onMoveLater = { onMoveCustomWidget(c.widget.id, 1) },
                                            onClick = { onOpenAddWidget(c.widget) },
                                            onRemove = { onRemoveCustomWidget(c.widget.id) },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    is PlacedGridContent.HostedWidget -> {
                                        HostedAppWidgetCard(
                                            hosted = c.hosted,
                                            appWidgetHost = appWidgetHost,
                                            config = config,
                                            isEditMode = uiState.isHomeEditMode,
                                            onMoveEarlier = { onMoveHostedWidget(c.hosted.appWidgetId, -1) },
                                            onMoveLater = { onMoveHostedWidget(c.hosted.appWidgetId, 1) },
                                            onRemove = { onRemoveHostedWidget(c.hosted.appWidgetId) },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    is PlacedGridContent.Folder -> {
                                        val folderBadgeSum = c.apps.sumOf {
                                            uiState.liveActivity.notificationCounts[it.packageName] ?: 0
                                        }
                                        if (c.folder.isLarge2x2) {
                                            LargeHomeFolderTile(
                                                folder = c.folder,
                                                folderApps = c.apps,
                                                appIcons = uiState.appIcons,
                                                config = config,
                                                isEditMode = uiState.isHomeEditMode,
                                                notificationCount = folderBadgeSum,
                                                onLaunchApp = { app ->
                                                    if (uiState.isHomeEditMode) onSelectEditItem(placed.key)
                                                    else onLaunchApp(app)
                                                },
                                                onOpenFolder = {
                                                    if (uiState.isHomeEditMode) onSelectEditItem(placed.key)
                                                    else onOpenFolder(c.folder)
                                                },
                                                onRemove = { onDeleteFolder(c.folder.id) },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            HomeFolderTile(
                                                folder = c.folder,
                                                folderApps = c.apps,
                                                appIcons = uiState.appIcons,
                                                config = config,
                                                isEditMode = uiState.isHomeEditMode,
                                                notificationCount = folderBadgeSum,
                                                onRemove = { onDeleteFolder(c.folder.id) },
                                                onClick = {
                                                    if (uiState.isHomeEditMode) onSelectEditItem(placed.key)
                                                    else onOpenFolder(c.folder)
                                                },
                                                onLongClick = { onOpenFolder(c.folder) }
                                            )
                                        }
                                    }

                                    PlacedGridContent.AetherHub -> {
                                        AetherHubTile(
                                            config = config,
                                            onClick = { onOpenStudio(StudioTab.PRESETS) }
                                        )
                                    }

                                    is PlacedGridContent.App -> {
                                        val badgeCount = uiState.liveActivity.notificationCounts[c.app.packageName] ?: 0
                                        AppIconTile(
                                            app = c.app,
                                            iconBitmap = uiState.appIcons[c.app.packageName],
                                            config = config,
                                            isEditMode = uiState.isHomeEditMode,
                                            notificationCount = badgeCount,
                                            onRemoveFromHome = { onUnpinHomeApp(c.app) },
                                            onClick = {
                                                if (uiState.isHomeEditMode) onSelectEditItem(placed.key)
                                                else onLaunchApp(c.app)
                                            },
                                            onLongClick = { onLongPressApp(c.app) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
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
        containerColor = ObsidianSurface,
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD6DCE8),
        title = { Text("Edit Daily Quote", color = Color.White) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Quote or affirmation") },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = Color.White.copy(alpha = 0.65f),
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.ifBlank { "Happy Every Day — Live in your own confidence" }) }) {
                Text("Save", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White.copy(alpha = 0.78f))
            }
        }
    )
}

@Composable
private fun IosTodayViewPage(
    uiState: LauncherUiState,
    onOpenSearch: () -> Unit,
    onCycleArtwork: () -> Unit,
    onOpenAddWidget: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val config = uiState.config
    val telemetry = uiState.telemetry
    var minuteTick by remember { mutableStateOf(System.currentTimeMillis() / 60_000L) }
    LaunchedEffect(Unit) {
        while (true) {
            val nextTick = System.currentTimeMillis() / 60_000L
            if (nextTick != minuteTick) minuteTick = nextTick
            val delayMs = (60_000L - (System.currentTimeMillis() % 60_000L)).coerceIn(1_000L, 60_000L)
            delay(delayMs)
        }
    }

    val currentDate = remember(minuteTick) { Date() }
    val weekday = remember(minuteTick) {
        SimpleDateFormat("EEEE", Locale.getDefault()).format(currentDate).uppercase(Locale.getDefault())
    }
    val dayNumber = remember(minuteTick) {
        SimpleDateFormat("d", Locale.getDefault()).format(currentDate)
    }
    val monthYear = remember(minuteTick) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(currentDate)
    }
    val clockTime = remember(minuteTick, config.use24HourClock) {
        SimpleDateFormat(if (config.use24HourClock) "HH:mm" else "h:mm a", Locale.getDefault()).format(currentDate)
    }
    val fullDate = remember(minuteTick) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(currentDate)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 18.dp)
            .testTag("ios_today_view_page"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        // Authentic iOS Today View Search Bar
        item {
            LiquidGlassSurface(
                shape = CircleShape,
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSearch)
                    .testTag("today_view_search_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }
        }

        // Row 1: iOS Calendar 2x2 + Battery Ring 2x2
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    glassIntensity = config.glassIntensity,
                    specularBorders = config.specularBorders,
                    blendPreset = config.blendPreset,
                    modifier = Modifier
                        .weight(1f)
                        .height(156.dp)
                        .clickable(onClick = onOpenAddWidget)
                        .testTag("today_calendar_widget")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = weekday,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = Color(0xFFFF453A)
                            )
                            Text(
                                text = dayNumber,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.Light
                                ),
                                color = Color.White
                            )
                        }
                        Text(
                            text = monthYear,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.74f)
                        )
                    }
                }

                BatteryRingWidget(
                    config = config,
                    telemetry = telemetry,
                    onClick = onOpenStudio,
                    compact = false,
                    modifier = Modifier
                        .weight(1f)
                        .height(156.dp)
                )
            }
        }

        // Row 2: Wide iOS Clock & Date Glass Widget
        item {
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                glassIntensity = config.glassIntensity,
                specularBorders = config.specularBorders,
                blendPreset = config.blendPreset,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenStudio)
                    .testTag("today_clock_widget")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Local Time",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Local Time",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.76f)
                            )
                        }
                        Text(
                            text = fullDate,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Text(
                        text = clockTime,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White
                    )
                }
            }
        }

        // Row 3: Wide iOS Photos Featured Widget
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                ArtFramePhotoWidget(
                    config = config,
                    overrideArtwork = null,
                    frameStyle = PhotoWidgetFrameStyle.FROSTED_CARD,
                    onClick = onCycleArtwork,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Featured Photo",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = config.selectedArtwork.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "Tap to cycle",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }

        // Bottom frosted iOS "Edit" pill
        item {
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    glassIntensity = config.glassIntensity,
                    specularBorders = config.specularBorders,
                    blendPreset = config.blendPreset,
                    modifier = Modifier
                        .clickable(onClick = onOpenAddWidget)
                        .testTag("today_view_edit_button")
                ) {
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

