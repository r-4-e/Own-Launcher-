package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.FocusMode
import com.example.model.OsBlendPreset
import com.example.viewmodel.LauncherViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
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
  fun `dynamic island and media controls toggle state`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    assertFalse(vm.uiState.value.isIslandExpanded)
    vm.toggleIslandExpanded()
    assertTrue(vm.uiState.value.isIslandExpanded)

    vm.toggleMediaPlay()
    assertTrue(vm.uiState.value.timerState.mediaPlaying)
    val initialTrack = vm.uiState.value.timerState.trackTitle
    vm.skipTrack()
    assertTrue(vm.uiState.value.timerState.trackTitle != initialTrack)
  }
}
