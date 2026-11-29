package com.example

import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.CustomPhotoWidget
import com.example.model.HomeGridItem
import com.example.model.HomeLayoutPacker
import com.example.model.HomeWidgetType
import com.example.model.HostedAppWidget
import com.example.model.LauncherConfig
import com.example.model.WidgetSizeSpan
import com.example.model.WidgetSurfaceStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun homeLayoutPacker_spillsExtraAppsOntoAdditionalHorizontalPages() {
        val config = LauncherConfig(gridColumns = 4)
        val apps = (1..20).map { i ->
            HomeGridItem.AppItem(
                AppEntry(
                    packageName = "com.test.app$i",
                    activityName = "MainActivity",
                    label = "App $i",
                    category = AppCategory.UTILITIES
                )
            )
        }
        val items = listOf(HomeGridItem.AetherHub) + apps

        val pages = HomeLayoutPacker.packHomePages(
            config = config,
            allOrderedItems = items,
            availableHeightDp = 580f,
            showDefaultLauncherBanner = false,
            isEditMode = false
        )

        assertTrue("Expected apps to overflow onto multiple horizontal pages", pages.size >= 2)
        val totalPacked = pages.sumOf { it.items.size }
        assertEquals(items.size, totalPacked)
        assertTrue("First page should hold clock & widgets", pages.first().showClockAndWidgets)
        assertTrue("Second page should not duplicate hero clock", !pages[1].showClockAndWidgets)
    }

    @Test
    fun homeLayoutPacker_allocatesNewPageForDedicatedWidgetAndDeletesWhenEmpty() {
        val widgetPage2 = CustomPhotoWidget(
            id = "w1",
            widgetType = HomeWidgetType.CALENDAR,
            surfaceStyle = WidgetSurfaceStyle.CLEAR_GLASS,
            sizeSpan = WidgetSizeSpan.FEATURED_2X2,
            pageIndex = 2
        )
        val configWithWidget = LauncherConfig(
            gridColumns = 4,
            customWidgets = listOf(widgetPage2)
        )

        val pagesWithWidget = HomeLayoutPacker.packHomePages(
            config = configWithWidget,
            allOrderedItems = listOf(HomeGridItem.AetherHub),
            availableHeightDp = 620f,
            showDefaultLauncherBanner = false,
            isEditMode = false
        )

        // Page 0 (hub) and Page 2 (widget) — Page 1 has no content so it is NOT left empty!
        assertEquals(2, pagesWithWidget.size)
        assertEquals(2, pagesWithWidget[1].pageIndex)
        assertEquals("w1", pagesWithWidget[1].widgets.first().id)

        // Removing the widget leaves zero empty extra pages
        val configAfterDelete = configWithWidget.copy(customWidgets = emptyList())
        val pagesAfterDelete = HomeLayoutPacker.packHomePages(
            config = configAfterDelete,
            allOrderedItems = listOf(HomeGridItem.AetherHub),
            availableHeightDp = 620f,
            showDefaultLauncherBanner = false,
            isEditMode = false
        )
        assertEquals(1, pagesAfterDelete.size)
    }

    @Test
    fun homeLayoutPacker_transientBlankPageAppearsOnlyWhileActiveAndCompactsOnDelete() {
        val config = LauncherConfig(gridColumns = 4)
        val withBlank = HomeLayoutPacker.packHomePages(
            config = config,
            allOrderedItems = listOf(HomeGridItem.AetherHub),
            availableHeightDp = 620f,
            showDefaultLauncherBanner = false,
            isEditMode = true,
            transientBlankPageIndex = 1
        )
        assertEquals(2, withBlank.size)
        assertTrue(withBlank[1].widgets.isEmpty() && withBlank[1].items.isEmpty())

        val withoutBlank = HomeLayoutPacker.packHomePages(
            config = config,
            allOrderedItems = listOf(HomeGridItem.AetherHub),
            availableHeightDp = 620f,
            showDefaultLauncherBanner = false,
            isEditMode = false,
            transientBlankPageIndex = null
        )
        assertEquals(1, withoutBlank.size)
    }

    @Test
    fun compactEmptyWidgetPages_collapsesRemovedMiddlePagesWhilePreservingAppPages() {
        val wPage3 = CustomPhotoWidget(id = "w3", widgetType = HomeWidgetType.WEATHER, pageIndex = 3)
        val hPage4 = HostedAppWidget(appWidgetId = 99, label = "Calendar", pageIndex = 4)

        val (compactedCustom, compactedHosted) = HomeLayoutPacker.compactEmptyWidgetPages(
            customWidgets = listOf(wPage3),
            hostedWidgets = listOf(hPage4),
            protectedPages = setOf(0, 1) // Page 0 and Page 1 still have apps
        )

        assertEquals(2, compactedCustom.first().pageIndex)
        assertEquals(3, compactedHosted.first().pageIndex)
    }

    @Test
    fun homeLayoutPacker_accountsForRichWidgetAndHostedWidgetHeights() {
        val calWidget = CustomPhotoWidget(
            id = "cal",
            widgetType = HomeWidgetType.CALENDAR,
            sizeSpan = WidgetSizeSpan.WIDE_2X1
        )
        val hosted = HostedAppWidget(appWidgetId = 42, sizeSpan = WidgetSizeSpan.WIDE_2X1)
        val height = HomeLayoutPacker.estimateCustomWidgetsHeightDp(
            widgets = listOf(calWidget),
            hostedWidgets = listOf(hosted),
            gridColumns = 4
        )
        assertTrue("Expected positive combined height", height >= 350)
    }
}
