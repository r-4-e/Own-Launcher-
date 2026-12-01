package com.example

import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.ClockWidgetVariant
import com.example.model.CustomPhotoWidget
import com.example.model.HomeFolder
import com.example.model.HomeGridItem
import com.example.model.HomeLayoutPacker
import com.example.model.HomeWidgetType
import com.example.model.HostedAppWidget
import com.example.model.LauncherConfig
import com.example.model.PlacedGridContent
import com.example.model.WidgetSizeSpan
import com.example.model.WidgetSurfaceStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    private fun fakeApp(idx: Int) = AppEntry(
        packageName = "com.test.app$idx",
        activityName = "MainActivity",
        label = "App $idx",
        category = AppCategory.UTILITIES
    )

    @Test
    fun homeLayoutPacker_spillsExtraAppsOntoAdditionalHorizontalPages() {
        val config = LauncherConfig(gridColumns = 4)
        val apps = (1..24).map { HomeGridItem.AppItem(fakeApp(it)) }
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

        assertEquals(2, pagesWithWidget.size)
        assertEquals(2, pagesWithWidget[1].pageIndex)
        assertEquals("w1", pagesWithWidget[1].widgets.first().id)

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
            protectedPages = setOf(0, 1)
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

    @Test
    fun homeLayoutPacker_packs2x2WidgetsAndAppsSideBySideWithoutCollision() {
        val weather2x2 = CustomPhotoWidget(
            id = "w_weather",
            widgetType = HomeWidgetType.WEATHER,
            sizeSpan = WidgetSizeSpan.COMPACT_1X1,
            orderIndex = 0
        )
        val clock2x2 = CustomPhotoWidget(
            id = "w_clock",
            widgetType = HomeWidgetType.CLOCK,
            clockVariant = ClockWidgetVariant.STACKED_BOLD,
            sizeSpan = WidgetSizeSpan.COMPACT_1X1,
            orderIndex = 1
        )
        val apps = (1..8).map { HomeGridItem.AppItem(fakeApp(it)) }
        val config = LauncherConfig(
            gridColumns = 4,
            customWidgets = listOf(weather2x2, clock2x2)
        )

        val pages = HomeLayoutPacker.packHomePages(
            config = config,
            allOrderedItems = apps,
            availableHeightDp = 720f,
            showDefaultLauncherBanner = false,
            isEditMode = false
        )

        val page0 = pages.first()
        val weatherPos = page0.placements.find { it.key == "widget:w_weather" }
        val clockPos = page0.placements.find { it.key == "widget:w_clock" }
        assertNotNull(weatherPos)
        assertNotNull(clockPos)
        assertEquals(0, weatherPos!!.row)
        assertEquals(0, weatherPos.col)
        assertEquals(2, weatherPos.colSpan)
        assertEquals(2, weatherPos.rowSpan)
        assertEquals(0, clockPos!!.row)
        assertEquals(2, clockPos.col)

        // Verify zero cell collisions across all placements on page 0
        val seenCells = mutableSetOf<Pair<Int, Int>>()
        for (item in page0.placements) {
            for (r in item.row until item.row + item.rowSpan) {
                for (c in item.col until item.col + item.colSpan) {
                    assertTrue("Collision at ($r, $c)", seenCells.add(r to c))
                }
            }
        }
    }

    @Test
    fun homeLayoutPacker_movingClockWidgetOrderChangesItsGridCoordinates() {
        val clockTop = CustomPhotoWidget(
            id = "clock_1",
            widgetType = HomeWidgetType.CLOCK,
            clockVariant = ClockWidgetVariant.STACKED_BOLD,
            sizeSpan = WidgetSizeSpan.COMPACT_1X1,
            orderIndex = 0
        )
        val apps = (1..8).map { HomeGridItem.AppItem(fakeApp(it)) }

        val pageTop = HomeLayoutPacker.packHomePages(
            config = LauncherConfig(gridColumns = 4, customWidgets = listOf(clockTop)),
            allOrderedItems = apps,
            availableHeightDp = 720f,
            showDefaultLauncherBanner = false,
            isEditMode = false
        ).first()
        val topPlacement = pageTop.placements.first { it.key == "widget:clock_1" }

        val clockMoved = clockTop.copy(orderIndex = 4)
        val pageMoved = HomeLayoutPacker.packHomePages(
            config = LauncherConfig(gridColumns = 4, customWidgets = listOf(clockMoved)),
            allOrderedItems = apps,
            availableHeightDp = 720f,
            showDefaultLauncherBanner = false,
            isEditMode = false
        ).first()
        val movedPlacement = pageMoved.placements.first { it.key == "widget:clock_1" }

        assertEquals(0, topPlacement.row)
        assertTrue("Expected moved clock widget to move below row 0", movedPlacement.row >= 1)
    }

    @Test
    fun homeLayoutPacker_supportsLarge2x2AndCompact1x1FoldersTogether() {
        val largeFolder = HomeFolder(
            id = "f_large",
            name = "Google",
            packages = listOf("com.test.app1", "com.test.app2"),
            isLarge2x2 = true,
            pageIndex = 0,
            orderIndex = 0
        )
        val smallFolder = HomeFolder(
            id = "f_small",
            name = "Daily",
            packages = listOf("com.test.app3", "com.test.app4"),
            isLarge2x2 = false,
            pageIndex = 0,
            orderIndex = 1
        )
        val items = listOf(
            HomeGridItem.FolderItem(largeFolder, listOf(fakeApp(1), fakeApp(2))),
            HomeGridItem.FolderItem(smallFolder, listOf(fakeApp(3), fakeApp(4))),
            HomeGridItem.AppItem(fakeApp(5))
        )

        val page0 = HomeLayoutPacker.packHomePages(
            config = LauncherConfig(gridColumns = 4, homeFolders = listOf(largeFolder, smallFolder)),
            allOrderedItems = items,
            availableHeightDp = 720f,
            showDefaultLauncherBanner = false,
            isEditMode = false
        ).first()

        val largePos = page0.placements.first { (it.content as? PlacedGridContent.Folder)?.folder?.id == "f_large" }
        val smallPos = page0.placements.first { (it.content as? PlacedGridContent.Folder)?.folder?.id == "f_small" }

        assertEquals(2, largePos.rowSpan)
        assertEquals(2, largePos.colSpan)
        assertEquals(1, smallPos.rowSpan)
        assertEquals(1, smallPos.colSpan)
        assertFalse(largePos.col == smallPos.col && largePos.row == smallPos.row)
    }

    @Test
    fun compactEmptyPagesForAll_collapsesGapsAcrossWidgetsAndFolders() {
        val widgetPage4 = CustomPhotoWidget(id = "w4", widgetType = HomeWidgetType.PHOTO, pageIndex = 4)
        val folderPage2 = HomeFolder(id = "f2", name = "Games", packages = listOf("com.g"), pageIndex = 2)

        val (cW, _, cF) = HomeLayoutPacker.compactEmptyPagesForAll(
            customWidgets = listOf(widgetPage4),
            hostedWidgets = emptyList(),
            folders = listOf(folderPage2),
            protectedPages = setOf(0)
        )

        assertEquals(1, cF.first().pageIndex)
        assertEquals(2, cW.first().pageIndex)
    }

    @Test
    fun lockSecurityUtils_hashesAndVerifiesPasscodesAndEnforcesFolderLimits() {
        assertEquals(18, com.example.security.LockSecurityUtils.MAX_FOLDER_APPS)
        assertEquals(9, com.example.security.LockSecurityUtils.FOLDER_APPS_PER_PAGE)

        val pages = (1..18).map { fakeApp(it) }.chunked(com.example.security.LockSecurityUtils.FOLDER_APPS_PER_PAGE)
        assertEquals(2, pages.size)
        assertEquals(9, pages[0].size)
        assertEquals(9, pages[1].size)

        assertTrue(com.example.security.LockSecurityUtils.isValidPasscode("2580", 4))
        assertFalse(com.example.security.LockSecurityUtils.isValidPasscode("258", 4))
        assertTrue(com.example.security.LockSecurityUtils.isValidPasscode("123456", 6))
        assertFalse(com.example.security.LockSecurityUtils.isValidPasscode("12ab56", 6))

        val salt = com.example.security.LockSecurityUtils.generateSalt()
        val hash = com.example.security.LockSecurityUtils.hashPasscode("2580", salt)
        assertTrue(com.example.security.LockSecurityUtils.verifyPasscode("2580", salt, hash))
        assertFalse(com.example.security.LockSecurityUtils.verifyPasscode("0000", salt, hash))
    }
}

