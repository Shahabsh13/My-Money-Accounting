package com.maymoney.app.exports

import com.maymoney.app.data.mapper.ExportedFilesWriteMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.usecase.exports.TrialBalanceExportRules
import com.maymoney.app.ui.feature.reports.BalancesUiTestData
import com.maymoney.app.ui.feature.reports.FamilyTrialUiTestData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * نوشتن‌های فاز C (C-9b بخش ۱) از راه ViewModelها با مخزن و use case واقعی روی `stored_values` درون‌حافظه ([ExportedFilesWriteTestStore]):
 * خروجی اکسل/PDF «گزارش مانده ها» و «ترازنامه آزمایشی» (رکورد در ابتدای `hesabno:exported_files` و فایل برای میزبان)، و در بایگانی حذف یک قلم،
 * «حذف همه» و «ذخیره» (پیام فقط پس از ذخیرهٔ موفق، B138). فقط کلید `hesabno:exported_files` نوشته می‌شود؛ `hesabno:currency` نه.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExportedFilesWriteViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun records(store: ExportedFilesWriteTestStore) = LegacyJson.parseToJsonElement(store.raw!!).jsonArray.map { it.jsonObject }

    @Test
    fun balancesExportsRecordTheFileAndHandItToTheHost() {
        val store = ExportedFilesWriteTestStore(initial = null)
        val setup = BalancesUiTestData.setup(edit = store.edit)
        val vm = setup.balances
        vm.exportExcel()
        val file = vm.state.value.download
        assertNotNull(file)
        assertEquals("مانده_حساب‌ها_1405-09-19.xlsx", file!!.filename)
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", file.mime)
        val first = records(store).single()
        assertEquals("exp-1767000000000", first["id"]!!.jsonPrimitive.content)
        assertEquals("گزارش مانده حساب‌ها", first["title"]!!.jsonPrimitive.content)
        assertEquals("۸ دی ۱۴۰۴، ۱۲:۵۰", first["createdAt"]!!.jsonPrimitive.content)
        assertEquals(file.record.itemCount, first["itemCount"]!!.jsonPrimitive.content.toInt())
        assertTrue(file.record.itemCount > 0)
        assertEquals(minOf(25, file.record.itemCount), first["tableData"]!!.jsonArray.size)
        // B139: برگهٔ xlsx راست‌به‌چپ.
        assertTrue(file.bytes.decodeToString().contains("rightToLeft=\"1\""))
        vm.consumeDownload()
        assertNull(vm.state.value.download)
        vm.exportPdf()
        assertEquals("مانده_حساب‌ها_1405-09-19.pdf.html", vm.state.value.download!!.filename)
        assertEquals(listOf("گزارش مانده حساب‌ها (PDF)", "گزارش مانده حساب‌ها"), records(store).map { it["title"]!!.jsonPrimitive.content })
        assertEquals(listOf(ExportedFilesWriteTestStore.KEY, ExportedFilesWriteTestStore.KEY), store.writtenKeys)
        assertEquals("toman", store.values["hesabno:currency"])
        assertEquals(0, setup.stored.writes)
    }

    @Test
    fun trialExportsUseTheFlattenedTreeAndNativeTotals() {
        val store = ExportedFilesWriteTestStore(initial = null)
        val setup = FamilyTrialUiTestData.setup(edit = store.edit)
        val vm = setup.trial
        vm.exportPdf()
        val file = vm.state.value.download!!
        assertEquals("ترازنامه_آزمایشی_1405-09-19.pdf.html", file.filename)
        val html = file.bytes.decodeToString()
        assertTrue(html.contains("<div><strong>تعداد حساب‌ها:</strong> ${com.maymoney.app.domain.usecase.exports.ExportFileRules.te(file.record.itemCount.toString())}</div>"))
        assertTrue(html.contains("<td colspan=\"3\" style=\"text-align: center;\">جمع کل</td>"))
        assertEquals("ترازنامه آزمایشی چهارستونی (PDF)", records(store).single()["title"]!!.jsonPrimitive.content)
        vm.exportExcel()
        val excel = vm.state.value.download!!
        assertEquals("ترازنامه آزمایشی چهارستونی", excel.record.title)
        assertEquals("جمع کل", excel.record.tableData!!.last().first().second)
        assertEquals(excel.record.itemCount + 1, excel.record.tableData!!.size)
        assertEquals(2, records(store).size)
        assertFalse(TrialBalanceExportRules.flatten(emptyList()).isNotEmpty())
    }

    @Test
    fun deleteOneRemovesOnlyThatRecordAndShowsTheToast() {
        val store = ExportedFilesWriteTestStore()
        val before = store.raw
        val vm = store.viewModel()
        val first = vm.state.value.items.first()
        vm.openViewer(first.index)
        vm.delete(first.index)
        val st = vm.state.value
        assertEquals("فایل «${first.title}» از بایگانی خروجی‌ها حذف شد.", st.toast!!.text)
        assertNull(st.viewer)
        assertEquals(LegacyJson.parseToJsonElement(ExportedFilesWriteMapper.delete(before, 0)!!), LegacyJson.parseToJsonElement(store.raw!!))
        assertEquals("همه (۳)", st.allLabel)
        vm.consumeToast()
        assertNull(vm.state.value.toast)
        assertEquals(listOf(ExportedFilesWriteTestStore.KEY), store.writtenKeys)
    }

    @Test
    fun clearAllRemovesTheKey() {
        val store = ExportedFilesWriteTestStore()
        val vm = store.viewModel()
        vm.openClear()
        vm.clearAll()
        val st = vm.state.value
        assertNull(store.raw)
        assertFalse(st.clearOpen)
        assertFalse(st.hasAny)
        assertEquals("تمام فایل‌های خروجی پاک شدند.", st.toast!!.text)
        assertEquals("toman", store.values["hesabno:currency"])
    }

    @Test
    fun saveAsksTheHostAndToastsOnlyAfterSuccess() {
        val store = ExportedFilesWriteTestStore()
        val vm = store.viewModel()
        val items = vm.state.value.items
        val html = items.first { it.hasHtml }
        vm.save(html.index)
        val plan = vm.state.value.saveRequest!!
        assertEquals(html.filename, plan.filename)
        assertEquals("text/html;charset=utf-8", plan.mime)
        assertNull(vm.state.value.toast)
        vm.saveDone(false)
        assertNull(vm.state.value.saveRequest)
        assertNull(vm.state.value.toast)
        val table = items.first { !it.hasHtml && it.tableRows.isNotEmpty() }
        vm.save(table.index)
        assertEquals(table.filename.replaceFirst(".xlsx", ".json"), vm.state.value.saveRequest!!.filename)
        vm.saveDone(true)
        assertEquals("فایل «${table.filename}» آماده ذخیره‌سازی شد.", vm.state.value.toast!!.text)
        assertTrue(store.writtenKeys.isEmpty())
    }
}
