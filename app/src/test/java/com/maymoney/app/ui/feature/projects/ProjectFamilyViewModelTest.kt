package com.maymoney.app.ui.feature.projects

import com.maymoney.app.domain.model.ProjectFamilyTab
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

/** ViewModel صفحهٔ «مدیریت پروژه و خانواده» (بند ۴-۲): متن‌ها برابر مرجع WebView (با اصلاح‌های Native)، زبانهٔ درون‌حافظه و هیچ نوشتنی. */
@OptIn(ExperimentalCoroutinesApi::class)
class ProjectFamilyViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun projectsThenMembersAndNeverWrites() {
        val f = ProjectFamilyUiTestData.viewModel()
        val s = f.vm.state.value
        assertTrue(s.loaded)
        assertEquals("مدیریت پروژه و خانواده", s.pageTitle)
        assertEquals(listOf("پروژه‌ها", "اعضای خانواده"), s.tabLabels)
        assertEquals(ProjectFamilyTab.PROJECTS, s.tab)
        val v = s.view!!
        assertEquals("پروژه‌ها", v.title)
        assertEquals("۸ مورد", v.countText) // اصلاح ۴ (WebView «8 مورد»)
        assertEquals("افزودن پروژه", v.addLabel)
        assertNull(v.emptyText)
        assertEquals("پروژه بازسازی آشپزخانه", v.rows[0].name)
        assertEquals(listOf(false, true, true, false, true, false, false, false), v.rows.map { it.used }) // «Home Office»: اصلاح ۳
        assertFalse(v.rows[1].deleteEnabled)
        assertEquals("استفاده‌شده در سند", s.usedBadge)
        assertEquals("ویرایش", s.editLabel)
        assertEquals("حذف", s.deleteLabel)
        f.vm.selectTab(ProjectFamilyTab.MEMBERS)
        val m = f.vm.state.value.view!!
        assertEquals("اعضای خانواده", m.title)
        assertEquals("۵ مورد", m.countText)
        assertEquals("افزودن عضو خانواده", m.addLabel)
        assertEquals(listOf("همسر", "علی", "سارا", "مادربزرگ", "بی‌فراداده"), m.rows.map { it.name })
        f.vm.open()
        assertEquals(ProjectFamilyTab.PROJECTS, f.vm.state.value.tab)
        assertEquals(0, f.stored.writes)
        assertEquals(14, f.repo.reads) // دو بار × هفت خواندن
    }

    @Test
    fun emptyAndTheme() {
        val f = ProjectFamilyUiTestData.viewModel(theme = "light", scenario = "empty")
        val s = f.vm.state.value
        assertEquals("light", s.themeRaw)
        assertEquals("هنوز پروژه‌ای تعریف نشده است.", s.view!!.emptyText)
        assertEquals("۰ مورد", s.view!!.countText)
        f.vm.selectTab(ProjectFamilyTab.MEMBERS)
        assertEquals("هنوز عضو خانواده‌ای تعریف نشده است.", f.vm.state.value.view!!.emptyText)
        assertEquals(0, f.stored.writes)
    }
}
