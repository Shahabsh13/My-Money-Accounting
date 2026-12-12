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
        assertEquals(SettingsRowKind.values().toList(), rows.map { it.kind })
        assertEquals(listOf("تنظیمات صفحه اول", "قفل امنیتی", "اعلان‌ها", "جداسازی ارقام"), rows.map { it.title })
        assertEquals(listOf("شخصی‌سازی", "غیرفعال", "۲۱:۰۰ · چک وام و قسط ۳ روز", "ویرگول فارسی"), rows.map { it.badge })
        assertEquals("تفکیک ارقام", rows[3].subtitle)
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
        assertEquals(listOf("شخصی‌سازی", "فعال", "خاموش · چک وام و قسط ۷ روز", "اسلش (/)"), s.view!!.rows.map { it.badge })
        f.vm.refresh()
        assertEquals(s.view, f.vm.state.value.view)
        assertEquals(0, f.dao.writes + f.stored.writes)
    }

    @Test
    fun tomanIsNeverShown() {
        // WebView: «تومان · کاما انگلیسی»؛ Native: فقط «کاما انگلیسی» (تصمیم صاحب پروژه).
        val rows = SettingsUiTestData.viewModel(scenario = "standardToman").vm.state.value.view!!.rows
        assertEquals("کاما انگلیسی", rows[3].badge)
        assertTrue(rows.none { it.badge.contains("تومان") || it.badge.contains("ریال") })
    }

    @Test
    fun fix1LockWithoutAValidPinIsInactive() {
        val rows = SettingsUiTestData.viewModel(scenario = "lockPostInvalidPin").vm.state.value.view!!.rows
        assertEquals("غیرفعال", rows[1].badge)
    }
}
