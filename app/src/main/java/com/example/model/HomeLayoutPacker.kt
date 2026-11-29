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

    fun estimateCustomWidgetsHeightDp(
        widgets: List<CustomPhotoWidget>,
        gridColumns: Int
    ): Int {
        if (widgets.isEmpty()) return 0
        val cols = gridColumns.coerceAtLeast(1)
        var totalHeight = 0
        var rowUsedCols = 0
        var rowMaxHeight = 0

        for (widget in widgets) {
            val spanCols = when (widget.sizeSpan) {
                WidgetSizeSpan.COMPACT_1X1 -> (cols / 2).coerceAtLeast(1)
                WidgetSizeSpan.WIDE_2X1, WidgetSizeSpan.FEATURED_2X2 -> cols
            }
            val height = when (widget.sizeSpan) {
                WidgetSizeSpan.COMPACT_1X1 -> 148
                WidgetSizeSpan.WIDE_2X1 -> 126
                WidgetSizeSpan.FEATURED_2X2 -> 212
            }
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
        isEditMode: Boolean
    ): List<HomePageContent> {
        val cols = config.gridColumns.coerceIn(4, 5)
        val iconSizeDp = config.iconSize.sizeDp
        val rowHeightDp = (iconSizeDp + (if (config.showAppLabels) 28 else 12) + 12).toFloat()
        val safeAvailable = availableHeightDp.coerceAtLeast(360f)

        val widgetsByPage = config.customWidgets.groupBy { it.pageIndex.coerceAtLeast(0) }
        val maxWidgetPage = config.customWidgets.maxOfOrNull { it.pageIndex.coerceAtLeast(0) } ?: 0

        fun rowCapacityForPage(pageIndex: Int): Int {
            val pageWidgets = widgetsByPage[pageIndex].orEmpty()
            val headerHeight = if (pageIndex == 0) {
                var h = 132f // Hero clock + At-a-glance pill + spacing
                if (showDefaultLauncherBanner) h += 68f
                if (isEditMode) h += 52f
                h += estimateAestheticWidgetsHeightDp(config)
                h
            } else {
                if (isEditMode) 52f else 14f
            }
            val customWidgetsHeight = estimateCustomWidgetsHeightDp(pageWidgets, cols)
            val editCardHeight = if (isEditMode) 56f else 0f
            val remaining = (safeAvailable - headerHeight - customWidgetsHeight - editCardHeight - 8f)
            val rows = floor((remaining + 12f) / rowHeightDp).toInt()
            val minRows = if (pageIndex == 0) 1 else 2
            return rows.coerceAtLeast(minRows) * cols
        }

        val pages = mutableListOf<HomePageContent>()
        var cursor = 0
        var pageIndex = 0
        val requestedMinTotalPages = maxOf(1 + config.extraHomePages, maxWidgetPage + 1)

        while (cursor < allOrderedItems.size || pageIndex < requestedMinTotalPages) {
            val cap = rowCapacityForPage(pageIndex)
            val end = (cursor + cap).coerceAtMost(allOrderedItems.size)
            val slice = if (cursor < end) allOrderedItems.subList(cursor, end) else emptyList()
            cursor = end
            pages.add(
                HomePageContent(
                    pageIndex = pageIndex,
                    showClockAndWidgets = pageIndex == 0,
                    widgets = widgetsByPage[pageIndex].orEmpty(),
                    items = slice
                )
            )
            pageIndex++
            if (pageIndex > 16) break
        }

        return pages
    }
}
