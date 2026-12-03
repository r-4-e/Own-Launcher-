package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.SystemActivityMonitor
import com.example.service.AetherLockCoordinator
import com.example.viewmodel.LauncherViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Aether", appName)
  }

  @Test
  fun `main activity launches and handles home intent without crashing`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
    val activity = controller.get()
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    controller.newIntent(homeIntent)
    assertFalse(activity.isFinishing)
    controller.pause().stop().destroy()
  }

  @Test
  fun `spotlight math evaluator computes valid expressions and rejects non-math`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)
    assertEquals("42", vm.evaluateQuickMath("6*7"))
    assertEquals("15", vm.evaluateQuickMath("(10 + 5) * 1"))
    assertEquals("2.5", vm.evaluateQuickMath("5 / 2"))
    assertNull(vm.evaluateQuickMath("camera"))
    assertNull(vm.evaluateQuickMath("123"))
  }

  @Test
  fun `overlay navigation routes app library without opening drawer`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    vm.openControlCenter()
    assertTrue(vm.uiState.value.showControlCenter)
    assertFalse(vm.uiState.value.showAppDrawer)

    vm.openAppDrawer()
    assertFalse(vm.uiState.value.showAppDrawer)
    assertFalse(vm.uiState.value.showControlCenter)
    assertEquals(999, vm.uiState.value.requestedHomeSubPage)

    vm.openSpotlight()
    assertTrue(vm.uiState.value.showSpotlight)
    assertFalse(vm.uiState.value.showAppDrawer)

    vm.dismissAllOverlays()
    assertFalse(vm.uiState.value.showSpotlight)
    assertFalse(vm.uiState.value.showCustomizationStudio)
  }

  @Test
  fun `home customize sheet and media controls toggle state`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    assertFalse(vm.uiState.value.showHomeCustomizeSheet)
    vm.openHomeCustomizeSheet()
    assertTrue(vm.uiState.value.showHomeCustomizeSheet)
    vm.dismissHomeCustomizeSheet()
    assertFalse(vm.uiState.value.showHomeCustomizeSheet)

    vm.toggleMediaPlay()
    assertTrue(vm.uiState.value.timerState.mediaPlaying)
    val initialTrack = vm.uiState.value.timerState.trackTitle
    vm.skipTrack()
    assertTrue(vm.uiState.value.timerState.trackTitle != initialTrack)
  }

  @Test
  fun `lock screen and curated artwork cycle cleanly`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    assertFalse(vm.uiState.value.showLockScreen)
    vm.openLockScreen()
    assertTrue(vm.uiState.value.showLockScreen)
    vm.unlockScreen()
    assertFalse(vm.uiState.value.showLockScreen)

    val beforeArt = vm.uiState.value.config.selectedArtwork
    vm.cycleCuratedArtwork()
    assertTrue(beforeArt != vm.uiState.value.config.selectedArtwork || vm.uiState.value.statusBannerMessage != null)
  }

  @Test
  fun `spotlight unit converter evaluates metric and imperial conversions`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)
    assertEquals("62.14 mi", vm.evaluateQuickMath("100 km to mi"))
    assertEquals("22.22 °C", vm.evaluateQuickMath("72 f to c"))
    assertEquals("25.4 cm", vm.evaluateQuickMath("10 in"))
  }

  @Test
  fun `add widget dialog and create folder dialog toggle cleanly`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    assertFalse(vm.uiState.value.showAddWidgetDialog)
    vm.openAddWidgetDialog(null)
    assertTrue(vm.uiState.value.showAddWidgetDialog)
    vm.dismissAddWidgetDialog()
    assertFalse(vm.uiState.value.showAddWidgetDialog)

    assertFalse(vm.uiState.value.showCreateFolderDialog)
    vm.openCreateFolderDialog()
    assertTrue(vm.uiState.value.showCreateFolderDialog)
    vm.dismissCreateFolderDialog()
    assertFalse(vm.uiState.value.showCreateFolderDialog)
  }

  @Test
  @Suppress("DEPRECATION")
  fun `notification counts aggregate valid notifications and ignore summaries`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val user = android.os.Process.myUserHandle()
    val whatsappNotif = android.app.Notification.Builder(app, "msg")
      .setContentTitle("Alex")
      .setContentText("Hey")
      .setNumber(3)
      .build()
    val summaryNotif = android.app.Notification.Builder(app, "msg")
      .setContentTitle("Summary")
      .setGroupSummary(true)
      .build()
    val gmailNotif = android.app.Notification.Builder(app, "mail")
      .setContentTitle("Inbox")
      .setNumber(5)
      .build()

    val sbns = arrayOf(
      android.service.notification.StatusBarNotification(
        "com.whatsapp", "com.whatsapp", 1, null, 1001, 0, 0,
        whatsappNotif, user, 1000L
      ),
      android.service.notification.StatusBarNotification(
        "com.whatsapp", "com.whatsapp", 2, null, 1001, 0, 0,
        summaryNotif, user, 1001L
      ),
      android.service.notification.StatusBarNotification(
        "com.google.android.gm", "com.google.android.gm", 3, null, 1002, 0, 0,
        gmailNotif, user, 1002L
      )
    )

    SystemActivityMonitor.updateFromNotifications(sbns)
    SystemActivityMonitor.pollDeviceAudioAndCallState(app)

    assertEquals(3, SystemActivityMonitor.activity.value.notificationCounts["com.whatsapp"])
    assertEquals(5, SystemActivityMonitor.activity.value.notificationCounts["com.google.android.gm"])

    SystemActivityMonitor.updateFromNotifications(emptyArray())
    SystemActivityMonitor.pollDeviceAudioAndCallState(app)
    assertTrue(SystemActivityMonitor.activity.value.notificationCounts.isEmpty())
  }

  private fun awaitCondition(timeoutMs: Long = 3000L, predicate: () -> Boolean) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      if (predicate()) return
      Thread.sleep(25)
    }
    org.robolectric.shadows.ShadowLooper.idleMainLooper()
  }

  @Test
  fun `createFolder toggleFolderSize and scatterAllAppsOnHome update launcher state`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    awaitCondition { vm.uiState.value.config.customWidgets.isNotEmpty() || !vm.uiState.value.isLoadingApps }

    vm.createFolder(
      name = "Socials",
      packages = listOf("com.whatsapp", "com.instagram.android"),
      isLarge2x2 = false
    )
    awaitCondition { vm.uiState.value.config.homeFolders.any { it.name == "Socials" } }

    val created = vm.uiState.value.config.homeFolders.firstOrNull { it.name == "Socials" }
    assertTrue(created != null)
    assertFalse(created!!.isLarge2x2)

    vm.toggleFolderSize(created.id)
    awaitCondition { vm.uiState.value.config.homeFolders.firstOrNull { it.id == created.id }?.isLarge2x2 == true }

    val resized = vm.uiState.value.config.homeFolders.first { it.id == created.id }
    assertTrue(resized.isLarge2x2)

    vm.scatterAllAppsOnHome()
    awaitCondition {
      vm.uiState.value.config.homeFolders.isEmpty() && !vm.uiState.value.config.autoGroupHomeFolders
    }

    assertTrue(vm.uiState.value.config.homeFolders.isEmpty())
    assertFalse(vm.uiState.value.config.autoGroupHomeFolders)
  }

  @Test
  @Suppress("DEPRECATION")
  fun `lock screen notifications extract titles texts and support dismiss and clear`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val user = android.os.Process.myUserHandle()
    val msgNotif = android.app.Notification.Builder(app, "chat")
      .setContentTitle("Elena")
      .setContentText("Meet at 7 PM?")
      .build()
    val mailNotif = android.app.Notification.Builder(app, "mail")
      .setContentTitle("Work Digest")
      .setContentText("3 new updates")
      .build()

    val sbns = arrayOf(
      android.service.notification.StatusBarNotification(
        "com.whatsapp", "com.whatsapp", 11, null, 1001, 0, 0,
        msgNotif, user, 2000L
      ),
      android.service.notification.StatusBarNotification(
        "com.google.android.gm", "com.google.android.gm", 12, null, 1002, 0, 0,
        mailNotif, user, 3000L
      )
    )

    SystemActivityMonitor.updateFromNotifications(app, sbns)
    SystemActivityMonitor.pollDeviceAudioAndCallState(app)

    val list = SystemActivityMonitor.activity.value.notifications
    assertEquals(2, list.size)
    assertEquals("Work Digest", list[0].title)
    assertEquals("Elena", list[1].title)
    assertEquals("Meet at 7 PM?", list[1].text)

    SystemActivityMonitor.dismissNotification(list[0].key)
    assertEquals(1, SystemActivityMonitor.activity.value.notifications.size)

    SystemActivityMonitor.clearAllClearableNotifications()
    assertTrue(SystemActivityMonitor.activity.value.notifications.isEmpty())
  }

  @Test
  fun `lock screen defaults hardcore to Creation Hands with Depth Effect enabled`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    awaitCondition { !vm.uiState.value.isLoadingApps || vm.uiState.value.config.lockDepthEffect }

    val cfg = vm.uiState.value.config
    assertEquals(com.example.model.LockWallpaperPreset.CREATION_HANDS, cfg.lockWallpaperPreset)
    assertTrue(cfg.lockDepthEffect)
    assertTrue(cfg.lockClockScale >= 1.7f)
    assertFalse(cfg.lockShowTopWidget)
    assertFalse(cfg.lockShowBottomWidgets)
  }

  @Test
  fun `folders enforce 18 app maximum and passcodes verify via view model`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    awaitCondition { !vm.uiState.value.isLoadingApps }

    val twentyTwoPackages = (1..22).map { "com.test.cap$it" }
    vm.createFolder(name = "Paged18", packages = twentyTwoPackages, isLarge2x2 = false)
    awaitCondition { vm.uiState.value.config.homeFolders.any { it.name == "Paged18" } }

    val folder = vm.uiState.value.config.homeFolders.first { it.name == "Paged18" }
    assertEquals(18, folder.packages.size)

    vm.addAppToFolder(folder.id, "com.test.cap99")
    awaitCondition { vm.uiState.value.statusBannerMessage != null }
    val afterAttempt = vm.uiState.value.config.homeFolders.first { it.id == folder.id }
    assertEquals(18, afterAttempt.packages.size)

    vm.setLockPasscode("4826", 4)
    awaitCondition { vm.uiState.value.config.lockPasscodeEnabled }
    assertTrue(vm.verifyLockPasscode("4826"))
    assertFalse(vm.verifyLockPasscode("9999"))

    vm.disableLockPasscode()
    awaitCondition { !vm.uiState.value.config.lockPasscodeEnabled }
    assertFalse(vm.uiState.value.config.lockPasscodeEnabled)
  }

  @Test
  fun `system activity monitor does not emit fake media when nothing is playing`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    SystemActivityMonitor.pollDeviceAudioAndCallState(app)

    val live = SystemActivityMonitor.activity.value
    assertFalse(live.hasActiveMediaSession)
    assertFalse(live.isMusicPlaying)
    assertEquals("", live.musicTitle)
    assertEquals("", live.musicArtist)
  }

  @Test
  @Suppress("DEPRECATION")
  fun `lock screen activity does not force screen wake on and resets showing state`() {
    AetherLockCoordinator.resetForTest()
    val controller = Robolectric.buildActivity(LockScreenActivity::class.java).setup()
    val activity = controller.get()

    val flags = activity.window.attributes.flags
    assertEquals(0, flags and android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
    assertTrue(LockScreenActivity.isShowing)
    assertTrue(AetherLockCoordinator.isLockActivityResumed)

    // Pausing/stopping without destroying must still clear showing & resumed state so future locks trigger
    controller.pause().stop()
    assertFalse(LockScreenActivity.isShowing)
    assertFalse(AetherLockCoordinator.isLockActivityResumed)

    controller.destroy()
    AetherLockCoordinator.resetForTest()
  }

  @Test
  fun `lock coordinator arms reliably across 10 consecutive screen off and wake cycles`() {
    AetherLockCoordinator.resetForTest()
    var nowMs = 1_000L

    for (cycle in 1..10) {
      AetherLockCoordinator.onScreenOff(nowMs)
      assertTrue("Cycle $cycle should arm lock pending", AetherLockCoordinator.isLockPending)
      assertTrue("Cycle $cycle should allow activity launch", AetherLockCoordinator.canAttemptActivityLaunch(nowMs + 40L))
      assertTrue("Cycle $cycle should allow MainActivity fallback overlay", AetherLockCoordinator.shouldShowOverlayInMainActivity())

      AetherLockCoordinator.markActivityLaunchRequested(nowMs + 40L)
      assertFalse("Duplicate launch within 250ms should be suppressed", AetherLockCoordinator.canAttemptActivityLaunch(nowMs + 100L))

      AetherLockCoordinator.onLockActivityResumed()
      assertFalse("While LockScreenActivity is resumed, MainActivity overlay should yield", AetherLockCoordinator.shouldShowOverlayInMainActivity())

      AetherLockCoordinator.onLockActivityPaused()
      AetherLockCoordinator.markUnlocked(nowMs + 500L)
      assertFalse(AetherLockCoordinator.isLockPending)
      assertFalse(AetherLockCoordinator.shouldShowOverlayInMainActivity())

      nowMs += 1_000L
    }

    AetherLockCoordinator.resetForTest()
  }

  @Test
  fun `default lockscreen is enabled by default and view model syncs lock coordinator`() {
    AetherLockCoordinator.resetForTest()
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    awaitCondition { !vm.uiState.value.isLoadingApps || vm.uiState.value.config.defaultLockScreenEnabled }
    assertTrue(vm.uiState.value.config.defaultLockScreenEnabled)
    assertTrue(AetherLockCoordinator.isLockEnabled)

    vm.openLockScreen()
    assertTrue(vm.uiState.value.showLockScreen)
    assertTrue(AetherLockCoordinator.isLockPending)

    vm.unlockScreen()
    assertFalse(vm.uiState.value.showLockScreen)
    assertFalse(AetherLockCoordinator.isLockPending)

    AetherLockCoordinator.resetForTest()
  }
}

