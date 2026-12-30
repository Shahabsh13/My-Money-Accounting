package com.maymoney.app.ui.feature.onboarding

import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.usecase.onboarding.OnboardingRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** مسیر کامل اجرای اول با ViewModel واقعی (217): تور، بازیابی (انتخابگر میزبان؛ B147 جایگزین شد)، مشخصات، دسترسی‌ها (کنش‌های C-8c)، یادآورها و پایان بی ارز (B146). */
@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun freshInstallWalksTheWholeWizardAndFinishesWithoutCurrency() {
        val f = OnboardingTestStore()
        val vm = f.vm
        vm.launch()
        assertTrue(vm.state.value.visible)
        assertEquals(OnboardingStep.INTRO, vm.state.value.step)
        assertEquals(OnboardingRules.IN_PROGRESS, f.values[OnboardingRules.KEY_IN_PROGRESS])
        repeat(3) { vm.nextSlide() }
        assertEquals(3, vm.state.value.slide)
        vm.nextSlide()
        assertEquals(OnboardingStep.RESTORE, vm.state.value.step)
        assertEquals("1", f.values[OnboardingRules.KEY_INTRO_DONE])
        // برش پشتیبان‌گیری (B147 جایگزین شد، تفاوت عمدی): «بازیابی از گوگل درایو» انتخابگر میزبان را می‌خواهد؛ پیش از انتخاب فایل
        // هیچ متن وضعیت و هیچ نوشتنی نیست، و لغو انتخاب (متن null) هم چیزی نمی‌نویسد.
        val before = f.values.toMap()
        vm.restore()
        assertEquals(OnboardingRestoreRequest.DRIVE, vm.state.value.restoreRequest)
        assertEquals("", vm.state.value.restoreStatus)
        vm.consumeRestoreRequest()
        vm.restoreFile()
        assertEquals(OnboardingRestoreRequest.FILE, vm.state.value.restoreRequest)
        vm.consumeRestoreRequest()
        vm.restoreText(null)
        assertEquals("", vm.state.value.restoreStatus)
        assertEquals(before, f.values.toMap())
        vm.goProfile()
        assertEquals(OnboardingStep.PROFILE, vm.state.value.step)
        vm.submitProfile()
        assertEquals(OnboardingRules.FIRST_REQUIRED, vm.state.value.firstError)
        assertTrue(vm.state.value.firstInvalid && vm.state.value.lastInvalid)
        assertNull(f.profile)
        // input: حلقه برداشته می‌شود ولی متن خطا تا «بعدی» بعدی می‌ماند.
        vm.setFirst("علی")
        assertFalse(vm.state.value.firstInvalid)
        assertEquals(OnboardingRules.FIRST_REQUIRED, vm.state.value.firstError)
        vm.setLast("رضایی")
        vm.setMobile("۰۹۱۲۳۴۵۶۷۸۹")
        vm.submitProfile()
        assertEquals(OnboardingStep.PERMISSIONS, vm.state.value.step)
        assertEquals("علی رضایی", f.profile?.fullName)
        assertEquals("09123456789", f.profile?.mobile)
        assertEquals("1405/10/08", f.profile?.joinDate)
        // دسترسی‌ها: فقط حافظه داده‌شده (اندروید ۱۴)؛ کلید اعلان ⇒ پنجرهٔ سیستم.
        assertEquals(listOf(false, false, false, true), vm.state.value.permissions.map { it.granted })
        vm.togglePermission(PermissionKey.NOTIFICATIONS)
        assertEquals(listOf(PermissionKey.NOTIFICATIONS), vm.state.value.deviceRequest?.request?.keys)
        f.permissions.device.answer(PermissionKey.NOTIFICATIONS, true)
        vm.deviceRequestDone()
        assertNull(vm.state.value.deviceRequest)
        assertTrue(vm.state.value.permissions.first { it.key == PermissionKey.NOTIFICATIONS }.granted)
        // کلید روشن ⇒ خاموش در hesabno:permissions (مثل `__hesabnoOnNativePermissionResult(key, false)`).
        vm.togglePermission(PermissionKey.STORAGE)
        assertFalse(vm.state.value.permissions.first { it.key == PermissionKey.STORAGE }.granted)
        vm.nextFromPermissions()
        assertEquals(OnboardingStep.PREFERENCES, vm.state.value.step)
        assertEquals("09:00 PM", vm.state.value.timeLabel)
        vm.toggleDaily()
        vm.setTime("07:30")
        assertEquals("07:30 AM", vm.state.value.timeLabel)
        vm.selectDays("7")
        vm.finish()
        assertFalse(vm.state.value.visible)
        assertEquals(1L, vm.state.value.finishedSeq)
        assertEquals("false", f.values[OnboardingRules.KEY_REMINDER])
        assertEquals("07:30", f.values[OnboardingRules.KEY_REMINDER_TIME])
        assertEquals("7", f.values[OnboardingRules.KEY_CHECK_ALERT_DAYS])
        assertEquals("1", f.values[OnboardingRules.KEY_PROFILE_DONE])
        assertFalse(OnboardingRules.KEY_IN_PROGRESS in f.values)
        assertFalse(OnboardingTestStore.CURRENCY in f.values)
        // باز شدن دوباره: هیچ.
        vm.launch()
        assertFalse(vm.state.value.visible)
        // B183: تصمیم «هیچ» هم پردهٔ آغاز را آزاد می‌کند (خانه پس از پرده).
        assertTrue(vm.state.value.startResolved)
    }

    /** B183 (N4): پیش از launch تصمیم شروع معلوم نیست (پردهٔ آغاز می‌ماند)؛ نصب تازه ⇒ تور با startResolved و visible در یک وضعیت. */
    @Test
    fun launchResolvesTheStartTogetherWithTheTour() {
        val f = OnboardingTestStore()
        assertFalse(f.vm.state.value.startResolved)
        f.vm.launch()
        assertTrue(f.vm.state.value.startResolved && f.vm.state.value.visible)
        assertEquals(OnboardingStep.INTRO, f.vm.state.value.step)
    }

    @Test
    fun backStepsAndPreviewStart() {
        val f = OnboardingTestStore(mapOf(OnboardingRules.KEY_PROFILE_DONE to "1", OnboardingRules.KEY_INTRO_DONE to "1"))
        val vm = f.vm
        vm.launch()
        assertFalse(vm.state.value.visible)
        vm.previewStart()
        assertTrue(vm.state.value.visible)
        assertEquals(OnboardingStep.RESTORE, vm.state.value.step)
        assertFalse(vm.back())
        vm.goProfile()
        assertTrue(vm.back())
        assertEquals(OnboardingStep.RESTORE, vm.state.value.step)
        vm.closePreview()
        assertFalse(vm.state.value.visible)
    }

    @Test
    fun skipIntroAndLightTheme() {
        val f = OnboardingTestStore(theme = "light")
        f.vm.launch()
        assertTrue(f.vm.state.value.isLight)
        f.vm.skipIntro()
        assertEquals(OnboardingStep.RESTORE, f.vm.state.value.step)
        assertEquals("1", f.values[OnboardingRules.KEY_INTRO_DONE])
    }

    @Test
    fun timeLabelFollowsChromiumTimeInput() {
        assertEquals("09:00 PM", OnboardingRules.timeLabel("21:00"))
        assertEquals("12:05 AM", OnboardingRules.timeLabel("00:05"))
        assertEquals("12:00 PM", OnboardingRules.timeLabel("12:00"))
        assertEquals("bad", OnboardingRules.timeLabel("bad"))
    }

    /** 217 `applyBackupJsonString`: موفقیت ⇒ پیام سبز، نام/موبایل از پروفایل بازیابی‌شده و «بعدی» بی پیکان؛ شکست ⇒ پیام خطا. */
    @Test
    fun onboardingRestoreAppliesTheBackupAndPrefillsTheProfile() {
        val calls = mutableListOf<String>()
        var ok = false
        val f = OnboardingTestStore()
        val vm = OnboardingViewModel(
            com.maymoney.app.domain.usecase.onboarding.EditOnboardingUseCase(f.repository), f.stored, { "1405/10/08" },
            restoreBackup = { text ->
                calls += text
                if (ok) com.maymoney.app.domain.model.BackupWriteResult(true, com.maymoney.app.data.backup.BackupRestoreComposer.ONBOARDING_OK)
                else com.maymoney.app.domain.model.BackupWriteResult(false, com.maymoney.app.data.backup.BackupRestoreComposer.ONBOARDING_EMPTY)
            },
            restoredProfile = { Triple("سارا", "محمدی", "09121112233") },
        )
        vm.previewStart()
        vm.restoreText("{}")
        assertEquals(com.maymoney.app.data.backup.BackupRestoreComposer.ONBOARDING_EMPTY, vm.state.value.restoreStatus)
        assertFalse(vm.state.value.restored)
        ok = true
        vm.restoreText("{\"storageData\":{}}")
        assertEquals(com.maymoney.app.data.backup.BackupRestoreComposer.ONBOARDING_OK, vm.state.value.restoreStatus)
        assertTrue(vm.state.value.restored)
        assertEquals("سارا", vm.state.value.first)
        assertEquals("محمدی", vm.state.value.last)
        assertEquals("09121112233", vm.state.value.mobile)
        assertEquals(2, calls.size)
    }
}
