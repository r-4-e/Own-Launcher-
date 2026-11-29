package com.example

import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.CustomPhotoWidget
import com.example.model.HomeGridItem
import com.example.model.HomeLayoutPacker
import com.example.model.LauncherConfig
import com.example.model.WidgetSizeSpan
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
    fun homeLayoutPacker_allocatesNewPageForDedicatedWidget() {
        val widgetPage2 = CustomPhotoWidget(
            id = "w1",
            sizeSpan = WidgetSizeSpan.FEATURED_2X2,
            pageIndex = 2
        )
        val config = LauncherConfig(
            gridColumns = 4,
            customWidgets = listOf(widgetPage2),
            extraHomePages = 2
        )

        val pages = HomeLayoutPacker.packHomePages(
            config = config,
            allOrderedItems = listOf(HomeGridItem.AetherHub),
            availableHeightDp = 620f,
            showDefaultLauncherBanner = false,
            isEditMode = false
        )

        assertEquals(3, pages.size)
        assertEquals(1, pages[2].widgets.size)
        assertEquals("w1", pages[2].widgets.first().id)
    }
}
