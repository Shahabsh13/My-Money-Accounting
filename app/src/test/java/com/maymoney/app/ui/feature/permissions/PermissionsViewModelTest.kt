package com.maymoney.app.ui.feature.permissions

import com.maymoney.app.domain.model.PermissionBarTone
import com.maymoney.app.domain.model.PermissionKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** ViewModel «مدیریت دسترسی‌ها» (بند ۵-۲): وضعیت‌ها، آکاردئون توضیحات در حافظه، تم، و هیچ نوشتن یا درخواست مجوز. */
@OptIn(ExperimentalCoroutinesApi::class)
class PermissionsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun storageOnlyMatchesTheBrowserReferenceView() {
        val f = PermissionsUiTestData.viewModel()
        val s = f.vm.state.value
        assertTrue(s.loaded)
        val v = s.view!!
        assertEquals("مدیریت دسترسی‌ها", s.title)
        assertEquals("(۲ از ۷ فعال)", v.countText)
        assertEquals("٪۲۹", v.percentText)
        assertEquals(PermissionBarTone.AMBER, v.barTone)
        assertEquals(listOf(true, false, false, false, false, false, true), v.cards.map { it.granted })
        assertEquals("ضروری سیستم", v.cards[0].criticalBadge)
        assertNull(s.expanded)
        assertEquals(0, f.dao.writes + f.stored.writes)
        assertEquals(1, f.device.reads)
    }

    @Test
    fun detailsAccordionIsInMemoryOnly() {
        val f = PermissionsUiTestData.viewModel("light", PermissionsUiTestData.allSeed, PermissionsUiTestData.all)
        assertEquals("light", f.vm.state.value.themeRaw)
        assertEquals("(۷ از ۷ فعال)", f.vm.state.value.view!!.countText)
        assertEquals(PermissionBarTone.EMERALD, f.vm.state.value.view!!.barTone)
        f.vm.toggleDetails(PermissionKey.STORAGE)
        assertEquals(PermissionKey.STORAGE, f.vm.state.value.expanded)
        f.vm.toggleDetails(PermissionKey.SMS)
        assertEquals(PermissionKey.SMS, f.vm.state.value.expanded)
        f.vm.toggleDetails(PermissionKey.SMS)
        assertNull(f.vm.state.value.expanded)
        f.vm.toggleDetails(PermissionKey.CAMERA)
        f.vm.open()
        assertNull(f.vm.state.value.expanded)
        assertEquals(2, f.device.reads)
        assertEquals(0, f.dao.writes + f.stored.writes)
    }

    @Test
    fun grantedSeedIsFourOfSeven() {
        val v = PermissionsUiTestData.viewModel(values = PermissionsUiTestData.grantedSeed).vm.state.value.view!!
        assertEquals("(۴ از ۷ فعال)", v.countText)
        assertEquals(listOf(true, false, false, false, true, true, true), v.cards.map { it.granted })
    }
}
