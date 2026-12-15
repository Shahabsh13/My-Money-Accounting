package com.maymoney.app.ui.feature.profile

import com.maymoney.app.domain.model.ProfileField
import com.maymoney.app.domain.usecase.profile.ProfileAvatarColors
import com.maymoney.app.domain.usecase.profile.ProfileSaveRules
import com.maymoney.app.profile.ProfileTestData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * ViewModel «ویرایش پروفایل» (بند ۸-۲) در برابر مرجع WebView (`profile/profile-reference.json`): نمای آغازین هر سناریو (با
 * اصلاح‌های B1/B2)، ویرایش فقط در حافظه با سربرگ زنده، خطاهای ذخیره (نام، موبایل، ایمیل)، ذخیرهٔ معتبرِ وصل‌نشده، کپی کد فقط با
 * موفقیت واقعی (B9)، و صفر نوشتن و صفر خواندن `hesabno:currency`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private val scheduler = TestCoroutineScheduler()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))

    @After fun tearDown() = Dispatchers.resetMain()

    private fun JsonObject.str(key: String) = this[key]!!.jsonPrimitive.content

    private fun assertNoWrites(f: ProfileUiTestData.Fixture) {
        assertEquals(0, f.profiles.writes)
        assertEquals(0, f.stored.writes)
        assertFalse("hesabno:currency" in f.stored.requested)
    }

    @Test
    fun openStateMatchesTheReferenceWhereWebViewHasNoBug() {
        for (name in listOf("none", "filled", "long", "twoWordFirst", "stone")) {
            val ref = ProfileTestData.scenarios.getValue(name)
            val f = ProfileUiTestData.viewModel(name)
            val s = f.vm.state.value
            assertTrue(name, s.loaded)
            assertEquals(name, ref.str("headerTitle"), s.title)
            assertEquals(name, ref.str("userCodeText"), s.userCodeText)
            assertEquals(name, ref.str("membershipDate"), s.membershipDate)
            assertEquals(name, ref.str("avatarEmoji"), s.avatarEmoji)
            val fields = ref["fields"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }
            assertEquals(
                name,
                fields,
                mapOf(ProfileTestData.FIRST to s.firstName, ProfileTestData.LAST to s.lastName, ProfileTestData.MOBILE to s.mobile, ProfileTestData.EMAIL to s.email),
            )
            assertFalse(s.pickerOpen)
            assertNull(s.toast)
            assertEquals(ProfileAvatarColors.COLORS, s.colors)
            assertEquals(3, s.emojiGroups.size)
            assertEquals(1, f.loads())
            assertNoWrites(f)
        }
        assertEquals("violet", ProfileUiTestData.viewModel("filled").vm.state.value.avatarColorId)
        assertEquals("teal", ProfileUiTestData.viewModel("long").vm.state.value.avatarColorId)
        assertEquals("stone", ProfileUiTestData.viewModel("stone").vm.state.value.avatarColorId)
    }

    @Test
    fun nativeFixesLegacyAndNullProfiles() {
        // B1 (تصمیم ۲): فیلدهای نام از fullName قدیمی پر می‌شوند؛ عنوان همان.
        val legacy = ProfileUiTestData.viewModel("legacy").vm.state.value
        assertEquals("رضا محمدی نژاد", legacy.title)
        assertEquals("رضا", legacy.firstName)
        assertEquals("محمدی نژاد", legacy.lastName)
        assertEquals("09120002233", legacy.mobile)
        // تاریخ قدیمی 1402/01/15 ⇒ امروز فقط در حافظه (B7/B8).
        assertEquals("۱۴۰۵/۰۹/۲۲", legacy.membershipDate)
        // B2: null صریح ⇒ «کاربر» و «HN-84920» (WebView «null null» و «کد کاربر: »)؛ رنگ ناشناخته ⇒ زمردی.
        val nulls = ProfileUiTestData.viewModel("nulls").vm.state.value
        assertEquals("کاربر", nulls.title)
        assertEquals("کد کاربر: HN-84920", nulls.userCodeText)
        assertEquals("۱۴۰۴/۱۲/۲۹", nulls.membershipDate)
        assertEquals("👤", nulls.avatarEmoji)
        assertEquals("emerald", nulls.avatarColorId)
    }

    @Test
    fun editsStayInMemoryAndTheHeaderIsLive() {
        val f = ProfileUiTestData.viewModel("filled")
        f.vm.togglePicker()
        assertTrue(f.vm.state.value.pickerOpen)
        f.vm.selectEmoji("🦉")
        f.vm.selectColor("teal")
        f.vm.setFirstName("رضا")
        f.vm.setLastName("کریمی")
        f.vm.setMobile("0912 000 1122")
        f.vm.setEmail("reza@example.com")
        val s = f.vm.state.value
        assertEquals("رضا کریمی", s.title)
        assertEquals("🦉", s.avatarEmoji)
        assertEquals("teal", s.avatarColorId)
        assertEquals("0912 000 1122", s.mobile)
        assertEquals("reza@example.com", s.email)
        f.vm.selectColor("Teal") // کلید دقیق؛ ناشناخته ⇒ زمردی
        assertEquals("emerald", f.vm.state.value.avatarColorId)
        f.vm.togglePicker()
        assertFalse(f.vm.state.value.pickerOpen)
        // باز شدن دوباره همه‌چیز را از پایگاه داده می‌خواند (چیزی ذخیره نشده بود).
        f.vm.open()
        val reopened = f.vm.state.value
        assertEquals("علی حسینی", reopened.title)
        assertEquals("💼", reopened.avatarEmoji)
        assertEquals(2, f.loads())
        assertNoWrites(f)
    }

    @Test
    fun saveShowsTheFirstNameErrorAndTypingClearsIt() {
        val f = ProfileUiTestData.viewModel("filled")
        f.vm.setFirstName("")
        // مثل WebView سربرگ فقط نام خانوادگی است.
        assertEquals("حسینی", f.vm.state.value.title)
        assertFalse(f.vm.save())
        val s = f.vm.state.value
        assertEquals(setOf(ProfileField.FIRST_NAME), s.errors)
        assertEquals(ProfileSaveRules.ERROR_FIRST_NAME, s.toast!!.text)
        assertEquals("⚠️ لطفاً نام خود را وارد کنید", s.toast!!.text)
        f.vm.setFirstName("ع")
        assertEquals(emptySet<ProfileField>(), f.vm.state.value.errors)
        assertNoWrites(f)
    }

    @Test
    fun saveValidatesMobileAndEmailLikeTheFirstRunScreen() {
        val f = ProfileUiTestData.viewModel("filled")
        f.vm.setMobile("abc-12")
        f.vm.setEmail("not-an-email")
        assertFalse(f.vm.save())
        assertEquals(setOf(ProfileField.MOBILE, ProfileField.EMAIL), f.vm.state.value.errors)
        assertEquals("شماره موبایل معتبر نیست", f.vm.state.value.toast!!.text)
        f.vm.setMobile("۰۹۱۲-۰۰۰-۱۱۲۲")
        assertEquals(setOf(ProfileField.EMAIL), f.vm.state.value.errors)
        assertFalse(f.vm.save())
        assertEquals("ایمیل معتبر نیست", f.vm.state.value.toast!!.text)
        f.vm.setEmail("")
        assertTrue(f.vm.save())
        assertNoWrites(f)
    }

    @Test
    fun validSaveIsNotWiredAndShowsNothing() {
        val f = ProfileUiTestData.viewModel("filled")
        f.vm.setFirstName("رضا")
        assertTrue(f.vm.save())
        val s = f.vm.state.value
        assertNull(s.toast)
        assertEquals(emptySet<ProfileField>(), s.errors)
        assertEquals("رضا حسینی", s.title)
        assertNoWrites(f)
        // پروفایل خالی (بی کلید): نام لازم است.
        val none = ProfileUiTestData.viewModel("none")
        assertFalse(none.vm.save())
        assertEquals(setOf(ProfileField.FIRST_NAME), none.vm.state.value.errors)
        assertNoWrites(none)
    }

    @Test
    fun copyShowsSuccessOnlyWhenTheClipboardReallyCopied() {
        val ok = ProfileUiTestData.viewModel("filled")
        ok.vm.copyCode()
        assertEquals(listOf("HN-84920"), ok.copies)
        assertTrue(ok.vm.state.value.copied)
        assertEquals("کد کاربری در کلیپ‌بورد کپی شد", ok.vm.state.value.toast!!.text)
        scheduler.advanceTimeBy(ProfileViewModel.COPIED_MS + 1)
        scheduler.runCurrent()
        assertFalse(ok.vm.state.value.copied)
        assertEquals("کد کاربری در کلیپ‌بورد کپی شد", ok.vm.state.value.toast?.text)
        scheduler.advanceTimeBy(ProfileViewModel.TOAST_MS)
        scheduler.runCurrent()
        assertNull(ok.vm.state.value.toast)

        // B9: شکست کلیپ‌بورد ⇒ بی ✓ و پیام «کد: …» (WebView در هر حال «کپی شد» می‌گفت).
        val failed = ProfileUiTestData.viewModel("nulls", clipboardWorks = false)
        failed.vm.copyCode()
        assertEquals(listOf("HN-84920"), failed.copies)
        assertFalse(failed.vm.state.value.copied)
        assertEquals("کد: HN-84920", failed.vm.state.value.toast!!.text)
        assertEquals("کد کاربری در کلیپ‌بورد کپی شد ✓", ProfileViewModel.webViewCopyToast("HN-84920", writeTextThrowsSynchronously = false))
        assertNoWrites(ok)
        assertNoWrites(failed)
    }

    @Test
    fun aNewToastReplacesTheOldOneAndCanBeDismissed() {
        val f = ProfileUiTestData.viewModel("filled")
        f.vm.copyCode()
        val first = f.vm.state.value.toast!!
        f.vm.setFirstName("")
        f.vm.save()
        val second = f.vm.state.value.toast!!
        assertTrue(second.id > first.id)
        assertEquals(ProfileSaveRules.ERROR_FIRST_NAME, second.text)
        f.vm.dismissToast()
        assertNull(f.vm.state.value.toast)
    }

    @Test
    fun themeIsLightOnlyForTheExactValue() {
        assertFalse(ProfileUiTestData.viewModel("filled").vm.state.value.isLight)
        assertTrue(ProfileUiTestData.viewModel("filled", light = true).vm.state.value.isLight)
    }

    @Test
    fun invalidFieldKeepsTheRoseRingEvenWhenFocused() {
        // B11 (تصمیم ۱۰): Native حلقهٔ صورتی را همیشه نشان می‌دهد.
        assertEquals(ProfilePalette.ErrorRing, ProfilePalette.ring(ProfilePalette.Light, invalid = true, focused = true))
        assertEquals(ProfilePalette.ErrorRing, ProfilePalette.ring(ProfilePalette.Dark, invalid = true, focused = false))
        assertEquals(ProfilePalette.Light.FocusRing, ProfilePalette.ring(ProfilePalette.Light, invalid = false, focused = true))
        assertNull(ProfilePalette.ring(ProfilePalette.Dark, invalid = false, focused = true))
        // رفتار WebView مستند: در تم روشن حلقهٔ فوکوس روی خطا می‌نشیند.
        assertEquals(ProfilePalette.Light.FocusRing, ProfilePalette.webViewRing(light = true, invalid = true, focused = true))
        assertEquals(ProfilePalette.ErrorRing, ProfilePalette.webViewRing(light = false, invalid = true, focused = true))
    }
}
