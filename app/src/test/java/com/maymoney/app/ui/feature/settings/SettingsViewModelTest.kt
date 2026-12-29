package com.maymoney.app.ui.feature.settings

import com.maymoney.app.domain.model.SettingsRowKind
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

/** ViewModel «تنظیمات پایه» (بند ۵-۲): ردیف‌ها برابر مرجع WebView (با تصمیم صاحب پروژه و اصلاح ۱)، تم، و هیچ نوشتن یا خواندن ارز. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun defaultsAndNeverWrites() {
        val f = SettingsUiTestData.viewModel()
        val s = f.vm.state.value
        assertTrue(s.loaded)
        assertEquals("تنظیمات پایه", s.title)
        val rows = s.view!!.rows
        // B154 (تفاوت عمدی، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۷:۱۴): ردیف «جداسازی ارقام» حذف شد ⇒ سه ردیف.
        assertEquals(listOf(SettingsRowKind.HOME_WIDGETS, SettingsRowKind.SECURITY, SettingsRowKind.NOTIFICATIONS), rows.map { it.kind })
        assertEquals(listOf("تنظیمات صفحه اول", "قفل امنیتی", "اعلان‌ها"), rows.map { it.title })
        assertEquals(listOf("شخصی‌سازی", "غیرفعال", "۲۱:۰۰ · چک وام و قسط ۳ روز"), rows.map { it.badge })
        assertTrue(rows.none { it.title == "جداسازی ارقام" || it.subtitle == "تفکیک ارقام" })
        assertEquals(0, f.dao.writes)
        assertEquals(0, f.stored.writes)
        assertFalse("hesabno:currency" in f.dao.requested)
        assertFalse("hesabno:currency" in f.stored.requested)
    }

    @Test
    fun valuesThemeAndRefresh() {
        val f = SettingsUiTestData.viewModel("light", "values")
        val s = f.vm.state.value
        assertEquals("light", s.themeRaw)
        // B154: قالب ذخیره‌شدهٔ «اسلش» دیگر ردیفی ندارد.
        assertEquals(listOf("شخصی‌سازی", "فعال", "خاموش · چک وام و قسط ۷ روز"), s.view!!.rows.map { it.badge })
        f.vm.refresh()
        assertEquals(s.view, f.vm.state.value.view)
        assertEquals(0, f.dao.writes + f.stored.writes)
    }

    @Test
    fun tomanIsNeverShown() {
        // WebView: «تومان · کاما انگلیسی»؛ Native: پیش‌تر فقط «کاما انگلیسی» (تصمیم صاحب پروژه)، از B154 بی ردیف قالب ارقام.
        val rows = SettingsUiTestData.viewModel(scenario = "standardToman").vm.state.value.view!!.rows
        assertEquals(3, rows.size)
        assertTrue(rows.none { it.badge.contains("کاما انگلیسی") })
        assertTrue(rows.none { it.badge.contains("تومان") || it.badge.contains("ریال") })
    }

    @Test
    fun fix1LockWithoutAValidPinIsInactive() {
        val rows = SettingsUiTestData.viewModel(scenario = "lockPostInvalidPin").vm.state.value.view!!.rows
        assertEquals("غیرفعال", rows[1].badge)
    }
}
