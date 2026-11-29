package com.example.model

import kotlin.math.floor

sealed interface HomeGridItem {
    data object AetherHub : HomeGridItem
    data class FolderItem(
        val folder: HomeFolder,
        val apps: List<AppEntry>
    ) : HomeGridItem

    data class AppItem(val app: AppEntry) : HomeGridItem
}

data class HomePageContent(
    val pageIndex: Int,
    val showClockAndWidgets: Boolean,
    val widgets: List<CustomPhotoWidget>,
    val hostedWidgets: List<HostedAppWidget>,
    val items: List<HomeGridItem>
)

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
        widget.widgetType == HomeWidgetType.CALENDAR && widget.sizeSpan != WidgetSizeSpan.COMPACT_1X1 -> 208
        widget.sizeSpan == WidgetSizeSpan.COMPACT_1X1 -> 152
        widget.sizeSpan == WidgetSizeSpan.WIDE_2X1 -> 132
        else -> 216
    }

    fun hostedWidgetHeightDp(widget: HostedAppWidget): Int = when (widget.sizeSpan) {
        WidgetSizeSpan.COMPACT_1X1 -> 152
        WidgetSizeSpan.WIDE_2X1 -> 144
        WidgetSizeSpan.FEATURED_2X2 -> 228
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
            val spanCols = when (widget.sizeSpan) {
                WidgetSizeSpan.COMPACT_1X1 -> (cols / 2).coerceAtLeast(1)
                WidgetSizeSpan.WIDE_2X1, WidgetSizeSpan.FEATURED_2X2 -> cols
            }
            addSpan(spanCols, widgetHeightDp(widget))
        }
        for (hosted in hostedWidgets) {
            val spanCols = when (hosted.sizeSpan) {
                WidgetSizeSpan.COMPACT_1X1 -> (cols / 2).coerceAtLeast(1)
                WidgetSizeSpan.WIDE_2X1, WidgetSizeSpan.FEATURED_2X2 -> cols
            }
            addSpan(spanCols, hostedWidgetHeightDp(hosted))
        }
        if (rowUsedCols > 0) {
            totalHeight += rowMaxHeight + 12
        }
        return totalHeight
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
        val iconSizeDp = config.iconCustomSizeDp.coerceIn(44f, 72f)
        val rowHeightDp = iconSizeDp + (if (config.showAppLabels) 28f else 12f) + 12f
        val safeAvailable = availableHeightDp.coerceAtLeast(360f)

        val widgetsByPage = config.customWidgets.groupBy { it.pageIndex.coerceAtLeast(0) }
        val hostedByPage = config.hostedAppWidgets.groupBy { it.pageIndex.coerceAtLeast(0) }
        val maxWidgetPage = maxOf(
            config.customWidgets.maxOfOrNull { it.pageIndex.coerceAtLeast(0) } ?: 0,
            config.hostedAppWidgets.maxOfOrNull { it.pageIndex.coerceAtLeast(0) } ?: 0
        )

        fun rowCapacityForPage(pageIndex: Int): Int {
            val pageWidgets = widgetsByPage[pageIndex].orEmpty()
            val pageHosted = hostedByPage[pageIndex].orEmpty()
            val headerHeight = if (pageIndex == 0) {
                var h = 10f
                if (config.showHomeClock) h += (config.homeClockSizeSp * 1.15f) + 8f
                if (config.showAtAGlancePill) h += 38f
                if (showDefaultLauncherBanner) h += 68f
                if (isEditMode) h += 54f
                h += estimateAestheticWidgetsHeightDp(config)
                h
            } else {
                if (isEditMode) 54f else 14f
            }
            val customWidgetsHeight = estimateCustomWidgetsHeightDp(pageWidgets, pageHosted, cols)
            val remaining = (safeAvailable - headerHeight - customWidgetsHeight - 10f)
            val rows = floor((remaining + 12f) / rowHeightDp).toInt()
            val minRows = if (pageIndex == 0) 1 else 2
            return rows.coerceAtLeast(minRows) * cols
        }

        val pages = mutableListOf<HomePageContent>()
        var cursor = 0
        var pageIndex = 0
        val targetBlank = transientBlankPageIndex?.coerceIn(1, 16)
        val requestedMinTotalPages = maxOf(
            1,
            maxWidgetPage + 1,
            if (targetBlank != null) targetBlank + 1 else 1
        )

        while (cursor < allOrderedItems.size || pageIndex < requestedMinTotalPages) {
            val cap = rowCapacityForPage(pageIndex)
            val end = (cursor + cap).coerceAtMost(allOrderedItems.size)
            val slice = if (cursor < end) allOrderedItems.subList(cursor, end) else emptyList()
            cursor = end
            val pageCustomWidgets = widgetsByPage[pageIndex].orEmpty()
            val pageHostedWidgets = hostedByPage[pageIndex].orEmpty()
            val hasContent = pageIndex == 0 ||
                slice.isNotEmpty() ||
                pageCustomWidgets.isNotEmpty() ||
                pageHostedWidgets.isNotEmpty() ||
                pageIndex == targetBlank

            if (hasContent) {
                pages.add(
                    HomePageContent(
                        pageIndex = pageIndex,
                        showClockAndWidgets = pageIndex == 0,
                        widgets = pageCustomWidgets,
                        hostedWidgets = pageHostedWidgets,
                        items = slice
                    )
                )
            }
            pageIndex++
            if (pageIndex > 16) break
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
}
