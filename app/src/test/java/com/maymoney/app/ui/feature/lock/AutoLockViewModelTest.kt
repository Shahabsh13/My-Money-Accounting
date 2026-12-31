package com.maymoney.app.ui.feature.lock

import com.maymoney.app.domain.model.DevicePreferenceKey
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

/** B212/B213 با ViewModel واقعی: «قفل خودکار» هنگام برگشت از پس‌زمینه و دکمهٔ قفل خانه؛ پیش‌فرض همان رفتار پیشین. */
@OptIn(ExperimentalCoroutinesApi::class)
class AutoLockViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun unlocked(f: LaunchLockTestStore) {
        f.vm.launchOnce()
        assertTrue(f.vm.state.value.visible)
        listOf("1", "2", "3", "4").forEach(f.vm::press)
        assertFalse(f.vm.state.value.visible)
    }

    @Test
    fun defaultNeverRelocksOnReturn() {
        val f = LaunchLockTestStore(LaunchLockTestStore.LOCKED)
        unlocked(f)
        f.vm.onForeground(24 * 3_600_000L)
        assertFalse(f.vm.state.value.visible)
    }

    @Test
    fun timedChoiceRelocksOnlyAfterMoreThanTheChosenTime() {
        val f = LaunchLockTestStore(LaunchLockTestStore.LOCKED, autoLockRaw = "5m")
        unlocked(f)
        f.vm.onForeground(4 * 60_000L)
        assertFalse(f.vm.state.value.visible)
        f.vm.onForeground(5 * 60_000L)
        assertFalse(f.vm.state.value.visible)
        f.vm.onForeground(5 * 60_000L + 1)
        assertTrue(f.vm.state.value.visible)
        assertFalse("relock is instant (no reveal of the data underneath)", f.vm.state.value.animatedEntry)
        assertEquals(0, f.vm.state.value.enteredCount)
        listOf("1", "2", "3", "4").forEach(f.vm::press)
        assertFalse(f.vm.state.value.visible)
    }

    @Test
    fun everyExitRelocksOnEveryReturn() {
        val f = LaunchLockTestStore(LaunchLockTestStore.LOCKED, autoLockRaw = "exit")
        unlocked(f)
        f.vm.onForeground(0L)
        assertTrue(f.vm.state.value.visible)
        assertFalse(f.vm.state.value.animatedEntry)
        listOf("1", "2", "3", "4").forEach(f.vm::press)
        assertFalse(f.vm.state.value.visible)
        f.vm.onForeground(1_500L)
        assertTrue(f.vm.state.value.visible)
    }

    @Test
    fun legacyCloseValueKeepsThePreviousBehaviour() {
        val f = LaunchLockTestStore(LaunchLockTestStore.LOCKED, autoLockRaw = "close")
        unlocked(f)
        f.vm.onForeground(24 * 3_600_000L)
        assertFalse(f.vm.state.value.visible)
    }

    @Test
    fun noRelockWithoutALock() {
        val f = LaunchLockTestStore(mapOf("hesabno:lock" to "false", "hesabno:pin" to "1234"), autoLockRaw = "1m")
        f.vm.launchOnce()
        assertFalse(f.vm.state.value.visible)
        f.vm.onForeground(3_600_000L)
        assertFalse(f.vm.state.value.visible)
        f.vm.lockNow()
        assertFalse(f.vm.state.value.visible)
    }

    @Test
    fun choicePersistsInDevicePreferencesOnly() {
        val f = LaunchLockTestStore(LaunchLockTestStore.LOCKED)
        assertEquals("close", f.autoLock.choice().id)
        assertTrue(f.autoLock.set("15m"))
        assertEquals("15m", f.prefs[DevicePreferenceKey.LOCK_AUTO])
        assertEquals("15m", f.autoLock.choice().id)
        assertFalse(f.autoLock.set("bogus"))
        assertEquals("15m", f.prefs[DevicePreferenceKey.LOCK_AUTO])
        // قفل هرگز `stored_values` را برای این تنظیم نمی‌نویسد (فقط کلیدهای خود قفل).
        assertFalse(f.values.containsKey(DevicePreferenceKey.LOCK_AUTO))
    }

    @Test
    fun lockNowShowsTheLockWithTheSoftEntry() {
        val f = LaunchLockTestStore(LaunchLockTestStore.BIOMETRIC)
        unlocked(f)
        f.vm.lockNow()
        assertTrue(f.vm.state.value.visible)
        assertTrue(f.vm.state.value.animatedEntry)
        assertTrue(f.vm.state.value.biometric)
    }
}
