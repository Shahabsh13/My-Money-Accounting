package com.maymoney.app.ui.feature.lock

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** قفل شروع با ViewModel واقعی: یک بار در عمر ViewModel، PIN درست/نادرست، «⌫»، اثر انگشت و ترمیم PIN نامعتبر (067). */
@OptIn(ExperimentalCoroutinesApi::class)
class LaunchLockViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun pinUnlocksOnlyWithTheSavedPin() {
        val f = LaunchLockTestStore(LaunchLockTestStore.LOCKED)
        val vm = f.vm
        vm.launchOnce()
        assertTrue(vm.state.value.visible)
        assertFalse(vm.state.value.biometric)
        assertTrue(vm.state.value.pristine)
        listOf("9", "9", "9", "9").forEach(vm::press)
        assertTrue(vm.state.value.error)
        assertEquals(0, vm.state.value.enteredCount)
        assertFalse(vm.state.value.pristine)
        vm.press("1")
        assertFalse(vm.state.value.error)
        vm.press("back")
        assertEquals(0, vm.state.value.enteredCount)
        listOf("1", "2", "3").forEach(vm::press)
        assertEquals(3, vm.state.value.enteredCount)
        vm.press("4")
        assertFalse(vm.state.value.visible)
        // یک بار در عمر ViewModel: بازسازی Activity دوباره قفل نمی‌کند.
        vm.launchOnce()
        assertFalse(vm.state.value.visible)
    }

    @Test
    fun biometricOnlyUnlocksOnSuccess() {
        val f = LaunchLockTestStore(LaunchLockTestStore.BIOMETRIC)
        val vm = f.vm
        vm.launchOnce()
        assertTrue(vm.state.value.biometric)
        vm.press("1")
        vm.requestBiometric()
        assertEquals(1L, vm.state.value.biometricRequest)
        vm.biometricResult(false)
        assertTrue(vm.state.value.visible && vm.state.value.error)
        assertEquals(1, vm.state.value.enteredCount)
        vm.biometricResult(true)
        assertFalse(vm.state.value.visible)
    }

    @Test
    fun invalidPinTurnsTheLockOffWithoutShowingIt() {
        val f = LaunchLockTestStore(mapOf("hesabno:lock" to "true", "hesabno:pin" to "12", "hesabno:biometric" to "true"))
        f.vm.launchOnce()
        assertFalse(f.vm.state.value.visible)
        assertEquals("false", f.values["hesabno:lock"])
        assertEquals("false", f.values["hesabno:biometric"])
        assertEquals("12", f.values["hesabno:pin"])
    }

    @Test
    fun lockOffShowsNothing() {
        val f = LaunchLockTestStore(mapOf("hesabno:lock" to "false", "hesabno:pin" to "1234"))
        f.vm.launchOnce()
        f.vm.previewLaunch()
        assertFalse(f.vm.state.value.visible)
        f.vm.requestBiometric()
        assertEquals(0L, f.vm.state.value.biometricRequest)
    }
}
