package com.maymoney.app.ui.feature.exported

import com.maymoney.app.domain.model.ExportedFileBadge
import com.maymoney.app.domain.model.ExportedFileTab
import com.maymoney.app.ui.feature.backup.BackupTestData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** بند ۷-۲: «فایل‌های خروجی» فقط می‌خواند؛ شمارنده‌های واقعی، نشان JSON، نام واقعی فایل و جست‌وجوی بی‌خطا (اصلاح‌های Native). */
@OptIn(ExperimentalCoroutinesApi::class)
class ExportedFilesViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun listShowsRealCountersAndFormattedRows() {
        val f = BackupTestData.exported()
        val s = f.vm.state.value
        assertEquals("همه (۴)", s.allLabel)
        assertEquals("اکسل (۲)", s.excelLabel)
        assertEquals("PDF (۱)", s.pdfLabel)
        assertEquals("۴ فایل ذخیره‌شده", s.savedLabel)
        assertTrue(s.hasAny)
        assertEquals(4, s.items.size)
        val pdf = s.items[0]
        assertEquals("صورتحساب بانک ملی (PDF)", pdf.title)
        assertEquals(ExportedFileBadge.PDF, pdf.badge)
        assertEquals("۲ ردیف", pdf.rows)
        assertEquals("۳.۹ کیلوبایت", pdf.size)
        assertEquals(ExportedFileBadge.BACKUP_JSON, s.items[2].badge)
        assertEquals("۲۵۳ ردیف", s.items[2].rows)
        assertEquals(0, f.stored.writes)
        assertFalse("hesabno:currency" in f.stored.reads)
    }

    @Test
    fun tabsSearchViewerAndClearDialog() {
        val f = BackupTestData.exported()
        f.vm.selectTab(ExportedFileTab.EXCEL)
        assertEquals(listOf("صورتحساب بانک ملی", "ترازنامه آزمایشی چهارستونی"), f.vm.state.value.items.map { it.title })
        assertEquals("۲ فایل ذخیره‌شده", f.vm.state.value.savedLabel)
        f.vm.openViewer(f.vm.state.value.items[0].index)
        val viewer = f.vm.state.value.viewer
        assertNotNull(viewer)
        assertEquals("صورتحساب_بانک ملی_1405-09-22.xlsx", viewer!!.filename)
        assertEquals("یکشنبه، ۱ آذر ۱۴۰۵", viewer.tableRows[0][1])
        assertEquals(Triple("حساب", "بانک ملی", true), viewer.summary[0].let { Triple(it.first, it.second, it.third != null) })
        f.vm.closeViewer()
        assertNull(f.vm.state.value.viewer)
        f.vm.selectTab(ExportedFileTab.ALL)
        f.vm.setQuery("PDF")
        assertEquals(1, f.vm.state.value.items.size)
        f.vm.openViewer(0)
        val report = f.vm.state.value.viewer?.report
        assertNotNull(report)
        assertEquals("امروز، ۲۲ آذر ۱۴۰۵", report!!.meta[1].value)
        assertTrue("امروز، ۲۲ آذر ۱۴۰۵" in f.vm.state.value.viewer!!.reportDates)
        f.vm.openClear()
        assertTrue(f.vm.state.value.clearOpen)
        f.vm.closeClear()
        f.vm.open()
        assertEquals("", f.vm.state.value.query)
        assertNull(f.vm.state.value.viewer)
        val empty = BackupTestData.exported(files = emptyList())
        empty.vm.openClear()
        assertFalse(empty.vm.state.value.clearOpen)
        assertEquals("همه (۰)", empty.vm.state.value.allLabel)
        assertEquals(0, f.stored.writes)
    }
}
