package com.example.model

import androidx.compose.runtime.Immutable
import kotlin.math.floor

@Immutable
sealed interface HomeGridItem {
    @Immutable
    data object AetherHub : HomeGridItem
    @Immutable
    data class FolderItem(
        val folder: HomeFolder,
        val apps: List<AppEntry>
    ) : HomeGridItem

    @Immutable
    data class AppItem(val app: AppEntry) : HomeGridItem
}

@Immutable
sealed interface PlacedGridContent {
    @Immutable
    data object AetherHub : PlacedGridContent
    @Immutable
    data class Widget(val widget: CustomPhotoWidget) : PlacedGridContent
    @Immutable
    data class HostedWidget(val hosted: HostedAppWidget) : PlacedGridContent
    @Immutable
    data class Folder(val folder: HomeFolder, val apps: List<AppEntry>) : PlacedGridContent
    @Immutable
    data class App(val app: AppEntry) : PlacedGridContent
}

@Immutable
data class PlacedGridItem(
    val key: String,
    val row: Int,
    val col: Int,
    val rowSpan: Int,
    val colSpan: Int,
    val content: PlacedGridContent
)

@Immutable
data class HomePageContent(
    val pageIndex: Int,
    val showClockAndWidgets: Boolean,
    val gridCols: Int = 4,
    val gridRows: Int = 6,
    val placements: List<PlacedGridItem> = emptyList(),
    val widgets: List<CustomPhotoWidget> = emptyList(),
    val hostedWidgets: List<HostedAppWidget> = emptyList(),
    val items: List<HomeGridItem> = emptyList()
)

private sealed interface AnchorEntry {
    val orderIndex: Int
    val colSpan: Int
    val rowSpan: Int
    val key: String

    data class CustomW(val w: CustomPhotoWidget, override val colSpan: Int, override val rowSpan: Int) : AnchorEntry {
        override val orderIndex: Int get() = w.orderIndex
        override val key: String get() = "widget:${w.id}"
    }

    data class HostedW(val h: HostedAppWidget, override val colSpan: Int, override val rowSpan: Int) : AnchorEntry {
        override val orderIndex: Int get() = h.orderIndex
        override val key: String get() = "hosted:${h.appWidgetId}"
    }

    data class FolderA(
        val folder: HomeFolder,
        val apps: List<AppEntry>,
        override val colSpan: Int,
        override val rowSpan: Int
    ) : AnchorEntry {
        override val orderIndex: Int get() = folder.orderIndex
        override val key: String get() = "folder:${folder.id}"
    }
}

object HomeLayoutPacker {

    fun estimateAestheticWidgetsHeightDp(config: LauncherConfig): Int {
        if (!config.showHomeWidgets || config.homeWidgetPreset == HomeWidgetPreset.MINIMAL_CLOCK) {
            return 0
        }
        return when (config.homeWidgetPreset) {
            HomeWidgetPreset.ORIGIN_ATOMIC -> 94
            HomeWidgetPreset.RENAISSANCE_SUITE -> 300
            HomeWidgetPreset.BAROQUE_EDITORIAL -> 352
            HomeWidgetPreset.FRESCO_EXPRESSIVE -> 156
            HomeWidgetPreset.MINIMAL_CLOCK -> 0
        }
    }

    fun widgetHeightDp(widget: CustomPhotoWidget): Int = when {
        widget.widgetType == HomeWidgetType.CALENDAR && widget.sizeSpan.spanRows >= 2 -> 208
        widget.sizeSpan == WidgetSizeSpan.MINI_1X1 -> 96
        widget.sizeSpan == WidgetSizeSpan.PILL_2X1 -> 92
        widget.sizeSpan == WidgetSizeSpan.WIDE_4X1 -> 96
        widget.sizeSpan == WidgetSizeSpan.COMPACT_1X1 -> 186
        widget.sizeSpan == WidgetSizeSpan.WIDE_2X1 -> 186
        else -> 236
    }

    fun hostedWidgetHeightDp(widget: HostedAppWidget): Int = when (widget.sizeSpan) {
        WidgetSizeSpan.MINI_1X1 -> 96
        WidgetSizeSpan.PILL_2X1, WidgetSizeSpan.WIDE_4X1 -> 96
        WidgetSizeSpan.COMPACT_1X1 -> 186
        WidgetSizeSpan.WIDE_2X1 -> 186
        WidgetSizeSpan.FEATURED_2X2 -> 236
    }

    fun estimateCustomWidgetsHeightDp(
        widgets: List<CustomPhotoWidget>,
        hostedWidgets: List<HostedAppWidget> = emptyList(),
        gridColumns: Int
    ): Int {
        if (widgets.isEmpty() && hostedWidgets.isEmpty()) return 0
        val cols = gridColumns.coerceAtLeast(1)
        var totalHeight = 0
        var rowUsedCols = 0
        var rowMaxHeight = 0

        fun addSpan(spanCols: Int, height: Int) {
            if (rowUsedCols > 0 && rowUsedCols + spanCols > cols) {
                totalHeight += rowMaxHeight + 12
                rowUsedCols = 0
                rowMaxHeight = 0
            }
            rowUsedCols += spanCols
            rowMaxHeight = maxOf(rowMaxHeight, height)
            if (rowUsedCols >= cols) {
                totalHeight += rowMaxHeight + 12
                rowUsedCols = 0
                rowMaxHeight = 0
            }
        }

        for (widget in widgets) {
            addSpan(widget.sizeSpan.resolvedCols(cols), widgetHeightDp(widget))
        }
        for (hosted in hostedWidgets) {
            addSpan(hosted.sizeSpan.resolvedCols(cols), hostedWidgetHeightDp(hosted))
        }
        if (rowUsedCols > 0) {
            totalHeight += rowMaxHeight + 12
        }
        return totalHeight
    }

    private fun computeRowsForPage(
        pageIndex: Int,
        config: LauncherConfig,
        availableHeightDp: Float,
        showDefaultLauncherBanner: Boolean,
        isEditMode: Boolean
    ): Int {
        val iconSizeDp = config.iconCustomSizeDp.coerceIn(44f, 72f)
        val rowHeightDp = iconSizeDp + (if (config.showAppLabels) 26f else 10f) + 10f
        val headerHeight = if (pageIndex == 0) {
            var h = 8f
            if (config.showHomeSearchBar) h += 52f
            if (config.showHomeClock) h += (config.homeClockSizeSp * 1.12f) + 8f
            if (config.showAtAGlancePill) h += 38f
            if (showDefaultLauncherBanner) h += 68f
            if (isEditMode) h += 52f
            h += estimateAestheticWidgetsHeightDp(config)
            h
        } else {
            var h = 8f
            if (isEditMode) h += 52f
            h
        }
        val remaining = (availableHeightDp.coerceAtLeast(360f) - headerHeight - 8f)
        return floor((remaining + 10f) / rowHeightDp).toInt().coerceIn(4, 7)
    }

    fun packHomePages(
        config: LauncherConfig,
        allOrderedItems: List<HomeGridItem>,
        availableHeightDp: Float,
        showDefaultLauncherBanner: Boolean,
        isEditMode: Boolean,
        transientBlankPageIndex: Int? = null
    ): List<HomePageContent> {
        val cols = config.gridColumns.coerceIn(4, 5)

        // Separate 1x1 standalone items (AetherHub + scattered apps) from folder/widget anchors
        // Folders that belong to a page are routed as anchors; if caller passed FolderItems without
        // explicit separation, honor FolderItem's folder.pageIndex/orderIndex as 2D anchors too.
        val anchorFoldersByPage = mutableMapOf<Int, MutableList<HomeGridItem.FolderItem>>()
        val standaloneItems = mutableListOf<HomeGridItem>()
        allOrderedItems.forEach { item ->
            when (item) {
                is HomeGridItem.FolderItem -> {
                    val p = item.folder.pageIndex.coerceAtLeast(0)
                    anchorFoldersByPage.getOrPut(p) { mutableListOf() }.add(item)
                }
                else -> standaloneItems.add(item)
            }
        }

        val widgetsByPage = config.customWidgets.groupBy { it.pageIndex.coerceAtLeast(0) }
        val hostedByPage = config.hostedAppWidgets.groupBy { it.pageIndex.coerceAtLeast(0) }

        val targetBlank = transientBlankPageIndex?.coerceIn(1, 16)
        val maxAnchorPage = maxOf(
            config.customWidgets.maxOfOrNull { it.pageIndex.coerceAtLeast(0) } ?: 0,
            config.hostedAppWidgets.maxOfOrNull { it.pageIndex.coerceAtLeast(0) } ?: 0,
            anchorFoldersByPage.keys.maxOrNull() ?: 0
        )

        val pendingAnchors = mutableListOf<AnchorEntry>()
        var standaloneCursor = 0
        var pageIndex = 0
        val pages = mutableListOf<HomePageContent>()

        while (standaloneCursor < standaloneItems.size ||
            pendingAnchors.isNotEmpty() ||
            pageIndex <= maxAnchorPage ||
            (targetBlank != null && pageIndex <= targetBlank)
        ) {
            if (pageIndex > 16) break

            val rows = computeRowsForPage(
                pageIndex = pageIndex,
                config = config,
                availableHeightDp = availableHeightDp,
                showDefaultLauncherBanner = showDefaultLauncherBanner,
                isEditMode = isEditMode
            )

            // Collect anchors assigned to this page plus any overflow from previous page
            val currentAnchors = mutableListOf<AnchorEntry>()
            currentAnchors.addAll(pendingAnchors)
            pendingAnchors.clear()

            widgetsByPage[pageIndex].orEmpty().forEach { w ->
                currentAnchors.add(
                    AnchorEntry.CustomW(
                        w = w,
                        colSpan = w.sizeSpan.resolvedCols(cols),
                        rowSpan = w.sizeSpan.spanRows.coerceIn(1, rows)
                    )
                )
            }
            hostedByPage[pageIndex].orEmpty().forEach { h ->
                currentAnchors.add(
                    AnchorEntry.HostedW(
                        h = h,
                        colSpan = h.sizeSpan.resolvedCols(cols),
                        rowSpan = h.sizeSpan.spanRows.coerceIn(1, rows)
                    )
                )
            }
            anchorFoldersByPage[pageIndex].orEmpty().forEach { fItem ->
                val span = if (fItem.folder.isLarge2x2) 2.coerceAtMost(cols) else 1
                val rSpan = if (fItem.folder.isLarge2x2) 2.coerceAtMost(rows) else 1
                currentAnchors.add(
                    AnchorEntry.FolderA(
                        folder = fItem.folder,
                        apps = fItem.apps,
                        colSpan = span,
                        rowSpan = rSpan
                    )
                )
            }

            currentAnchors.sortWith(compareBy<AnchorEntry> { it.orderIndex }.thenBy { it.key })

            val hasAnythingScheduled = currentAnchors.isNotEmpty() ||
                standaloneCursor < standaloneItems.size ||
                pageIndex == 0 ||
                pageIndex == targetBlank

            if (!hasAnythingScheduled) {
                pageIndex++
                continue
            }

            val occupied = Array(rows) { BooleanArray(cols) }
            val placements = mutableListOf<PlacedGridItem>()

            fun findFirstFit(colSpan: Int, rowSpan: Int): Pair<Int, Int>? {
                val cSpan = colSpan.coerceIn(1, cols)
                val rSpan = rowSpan.coerceIn(1, rows)
                for (r in 0..(rows - rSpan)) {
                    for (c in 0..(cols - cSpan)) {
                        var free = true
                        for (dr in 0 until rSpan) {
                            for (dc in 0 until cSpan) {
                                if (occupied[r + dr][c + dc]) {
                                    free = false
                                    break
                                }
                            }
                            if (!free) break
                        }
                        if (free) return r to c
                    }
                }
                return null
            }

            fun occupy(r: Int, c: Int, rowSpan: Int, colSpan: Int) {
                for (dr in 0 until rowSpan) {
                    for (dc in 0 until colSpan) {
                        occupied[r + dr][c + dc] = true
                    }
                }
            }

            fun placeNextStandalone(): Boolean {
                if (standaloneCursor >= standaloneItems.size) return false
                val pos = findFirstFit(1, 1) ?: return false
                val item = standaloneItems[standaloneCursor++]
                occupy(pos.first, pos.second, 1, 1)
                val (key, content) = when (item) {
                    HomeGridItem.AetherHub -> "hub" to PlacedGridContent.AetherHub
                    is HomeGridItem.AppItem -> "app:${item.app.packageName}" to PlacedGridContent.App(item.app)
                    is HomeGridItem.FolderItem -> "folder:${item.folder.id}" to PlacedGridContent.Folder(item.folder, item.apps)
                }
                placements.add(
                    PlacedGridItem(
                        key = key,
                        row = pos.first,
                        col = pos.second,
                        rowSpan = 1,
                        colSpan = 1,
                        content = content
                    )
                )
                return true
            }

            var flowCounter = 0
            for (anchor in currentAnchors) {
                while (flowCounter < anchor.orderIndex && placeNextStandalone()) {
                    flowCounter++
                }
                val pos = findFirstFit(anchor.colSpan, anchor.rowSpan)
                if (pos != null) {
                    occupy(pos.first, pos.second, anchor.rowSpan, anchor.colSpan)
                    val content = when (anchor) {
                        is AnchorEntry.CustomW -> PlacedGridContent.Widget(anchor.w)
                        is AnchorEntry.HostedW -> PlacedGridContent.HostedWidget(anchor.h)
                        is AnchorEntry.FolderA -> PlacedGridContent.Folder(anchor.folder, anchor.apps)
                    }
                    placements.add(
                        PlacedGridItem(
                            key = anchor.key,
                            row = pos.first,
                            col = pos.second,
                            rowSpan = anchor.rowSpan,
                            colSpan = anchor.colSpan,
                            content = content
                        )
                    )
                    flowCounter++
                } else {
                    pendingAnchors.add(anchor)
                }
            }

            // Fill remaining 1x1 gaps on this page with scattered apps
            while (placeNextStandalone()) {
                // continue packing until page is full or all apps placed
            }

            val pageCustomWidgets = placements.mapNotNull { (it.content as? PlacedGridContent.Widget)?.widget }
            val pageHostedWidgets = placements.mapNotNull { (it.content as? PlacedGridContent.HostedWidget)?.hosted }
            val pageGridItems = placements.mapNotNull {
                when (val c = it.content) {
                    PlacedGridContent.AetherHub -> HomeGridItem.AetherHub
                    is PlacedGridContent.Folder -> HomeGridItem.FolderItem(c.folder, c.apps)
                    is PlacedGridContent.App -> HomeGridItem.AppItem(c.app)
                    else -> null
                }
            }

            val hasContent = pageIndex == 0 ||
                placements.isNotEmpty() ||
                pageIndex == targetBlank

            if (hasContent) {
                pages.add(
                    HomePageContent(
                        pageIndex = pageIndex,
                        showClockAndWidgets = pageIndex == 0,
                        gridCols = cols,
                        gridRows = rows,
                        placements = placements.sortedWith(compareBy<PlacedGridItem> { it.row }.thenBy { it.col }),
                        widgets = pageCustomWidgets,
                        hostedWidgets = pageHostedWidgets,
                        items = pageGridItems
                    )
                )
            }
            pageIndex++
        }

        return pages
    }

    /**
     * Re-indexes widgets so any empty pages > 0 are automatically collapsed.
     */
    fun compactEmptyWidgetPages(
        customWidgets: List<CustomPhotoWidget>,
        hostedWidgets: List<HostedAppWidget>,
        protectedPages: Set<Int> = emptySet()
    ): Pair<List<CustomPhotoWidget>, List<HostedAppWidget>> {
        val occupiedPages = (customWidgets.map { it.pageIndex.coerceAtLeast(0) } +
            hostedWidgets.map { it.pageIndex.coerceAtLeast(0) } +
            protectedPages.map { it.coerceAtLeast(0) } + 0)
            .distinct()
            .sorted()

        val remap = occupiedPages.withIndex().associate { (newIdx, oldIdx) -> oldIdx to newIdx }
        val nextCustom = customWidgets.map { w ->
            w.copy(pageIndex = remap[w.pageIndex.coerceAtLeast(0)] ?: 0)
        }
        val nextHosted = hostedWidgets.map { h ->
            h.copy(pageIndex = remap[h.pageIndex.coerceAtLeast(0)] ?: 0)
        }
        return nextCustom to nextHosted
    }

    fun compactEmptyPagesForAll(
        customWidgets: List<CustomPhotoWidget>,
        hostedWidgets: List<HostedAppWidget>,
        folders: List<HomeFolder>,
        protectedPages: Set<Int> = emptySet()
    ): Triple<List<CustomPhotoWidget>, List<HostedAppWidget>, List<HomeFolder>> {
        val occupiedPages = (customWidgets.map { it.pageIndex.coerceAtLeast(0) } +
            hostedWidgets.map { it.pageIndex.coerceAtLeast(0) } +
            folders.map { it.pageIndex.coerceAtLeast(0) } +
            protectedPages.map { it.coerceAtLeast(0) } + 0)
            .distinct()
            .sorted()
        val remap = occupiedPages.withIndex().associate { (newIdx, oldIdx) -> oldIdx to newIdx }
        return Triple(
            customWidgets.map { it.copy(pageIndex = remap[it.pageIndex.coerceAtLeast(0)] ?: 0) },
            hostedWidgets.map { it.copy(pageIndex = remap[it.pageIndex.coerceAtLeast(0)] ?: 0) },
            folders.map { it.copy(pageIndex = remap[it.pageIndex.coerceAtLeast(0)] ?: 0) }
        )
    }
}
