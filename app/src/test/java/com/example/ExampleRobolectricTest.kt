package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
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
  fun `overlay navigation states switch mutually exclusively`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    vm.openControlCenter()
    assertTrue(vm.uiState.value.showControlCenter)
    assertFalse(vm.uiState.value.showAppDrawer)

    vm.openAppDrawer()
    assertTrue(vm.uiState.value.showAppDrawer)
    assertFalse(vm.uiState.value.showControlCenter)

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
  fun `add widget dialog opens and dismisses cleanly`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    assertFalse(vm.uiState.value.showAddWidgetDialog)
    vm.openAddWidgetDialog(null)
    assertTrue(vm.uiState.value.showAddWidgetDialog)
    vm.dismissAddWidgetDialog()
    assertFalse(vm.uiState.value.showAddWidgetDialog)
  }
}
