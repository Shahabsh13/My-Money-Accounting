package com.maymoney.app.exports

import com.maymoney.app.data.mapper.ExportedFilesWriteMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.BalanceExportAccount
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.ExportStamp
import com.maymoney.app.domain.model.TrialBalanceRow
import com.maymoney.app.domain.model.TrialExportRow
import com.maymoney.app.domain.model.TrialExportTotals
import com.maymoney.app.domain.usecase.exports.BalancesExportRules
import com.maymoney.app.domain.usecase.exports.ExportFileRules
import com.maymoney.app.domain.usecase.exports.TrialBalanceExportRules
import com.maymoney.app.domain.usecase.exports.XlsxSheetWriter
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

/**
 * خروجی‌های اکسل/PDF «گزارش مانده ها» و «ترازنامه آزمایشی» و نوشتن‌های بایگانی «فایل‌های خروجی» (فاز C، C-9b بخش ۱) در برابر **کد
 * واقعی** 067 (SheetJS 0.18.5، `X$`/`K$`/`q$`/`Y$`/`Vo`/`V$`/`H$`/`Ho`/`Zn`، `F` در `tq` و `N`/`y`/`j` در `yq`): fixture
 * `app/src/test/resources/exports/js-export-fixtures.json` از `tools/js/native-export-fixtures.cjs` (تازگی: `tests/native-export-fixtures.test.cjs`).
 * بایت‌های xlsx و متن HTML با `rtl = false`/`escape = false` دقیقاً برابر WebView‌اند؛ اصلاح‌های Native (B139 راست‌به‌چپ، B140 گریز HTML،
 * B141 حذف فقط همان قلم) واگرایی صریح‌اند.
 */
class ExportFileRulesTest {
    private val fixture: JsonObject = LegacyJson.parseToJsonElement(
        ExportFileRulesTest::class.java.getResourceAsStream("/exports/js-export-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject

    private val now = fixture["now"]!!.jsonPrimitive.longOrNull!!
    private val today = fixture["today"]!!.jsonPrimitive.content

    private fun scenario(name: String): JsonObject = fixture["scenarios"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content == name }

    private fun archive(name: String): JsonObject = fixture["archive"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content == name }

    private fun str(o: JsonObject, k: String): String? = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun stamp(s: JsonObject, format: String? = null) =
        ExportStamp(now, str(s["record"]!!.jsonObject, "createdAt")!!, today, format)

    private val accounts: List<BalanceExportAccount> = fixture["balanceAccounts"]!!.jsonArray.map { it.jsonObject }.map { a ->
        BalanceExportAccount(
            code = (a["code"] as? JsonPrimitive)?.content, name = str(a, "name"), group = str(a, "group"), groupName = str(a, "groupName"),
            nature = str(a, "nature"), balance = a["balance"]!!.jsonPrimitive.longOrNull!!,
        )
    }

    private fun long(o: JsonObject, k: String) = (o[k] as? JsonPrimitive)?.longOrNull ?: 0L

    private val trialRows: List<TrialExportRow> = fixture["trialRows"]!!.jsonArray.map { it.jsonObject }.map { r ->
        TrialExportRow(str(r, "code"), str(r, "name")!!, long(r, "debitFlow"), long(r, "creditFlow"), long(r, "debitBalance"), long(r, "creditBalance"))
    }

    private fun totals(name: String): TrialExportTotals = fixture["totals"]!!.jsonObject[name]!!.jsonObject.let {
        TrialExportTotals(long(it, "totalDebitFlow"), long(it, "totalCreditFlow"), long(it, "totalDebitBalance"), long(it, "totalCreditBalance"))
    }

    private fun assertMatches(s: JsonObject, file: ExportFile) {
        assertEquals(str(s, "filename"), file.filename)
        assertEquals(str(s, "mime"), file.mime)
        assertEquals(s["size"]!!.jsonPrimitive.longOrNull!!.toInt(), file.bytes.size)
        assertArrayEquals(Base64.getDecoder().decode(str(s, "base64")), file.bytes)
        assertEquals(s["record"], parsed(ExportedFilesWriteMapper.toJson(file.record).toString()))
        val stored = s["stored"]!!.jsonArray
        assertEquals(stored, parsed(ExportedFilesWriteMapper.prepend(null, file.record)))
    }

    private fun parsed(raw: String?): JsonElement? = raw?.let { LegacyJson.parseToJsonElement(it) }

    @Test
    fun balancesExcelIsByteIdenticalToSheetJsAndNativeSheetIsRightToLeft() {
        val s = scenario("balances-excel")
        assertMatches(s, BalancesExportRules.excel(accounts, stamp(s), rtl = false))
        val native = BalancesExportRules.excel(accounts, stamp(s))
        assertArrayEquals(Base64.getDecoder().decode(fixture["rtl"]!!.jsonObject["balances"]!!.jsonPrimitive.content), native.bytes)
        assertNotEquals(str(s, "base64"), Base64.getEncoder().encodeToString(native.bytes))
        assertEquals("۱۸.۱ کیلوبایت", ExportFileRules.sizeLabel(native.bytes.size.toLong()))
    }

    @Test
    fun emptyBalancesExcelMatches() {
        val s = scenario("balances-excel-empty")
        assertMatches(s, BalancesExportRules.excel(emptyList(), stamp(s), rtl = false))
    }

    @Test
    fun balancesPdfHtmlMatchesWebViewAndNativeEscapesAccountText() {
        val s = scenario("balances-pdf")
        assertMatches(s, BalancesExportRules.pdf(accounts, stamp(s), escape = false))
        val native = BalancesExportRules.pdf(accounts, stamp(s)).bytes.decodeToString()
        val web = str(s, "text")!!
        assertTrue(web.contains("<strong>حقوق & مزایا <ماهانه></strong>"))
        assertEquals(web.replace("<strong>حقوق & مزایا <ماهانه></strong>", "<strong>حقوق &amp; مزایا &lt;ماهانه&gt;</strong>"), native)
        val space = scenario("balances-pdf-space")
        assertMatches(space, BalancesExportRules.pdf(accounts, stamp(space, "space"), escape = false))
    }

    @Test
    fun trialBalanceExportsMatchWebView() {
        val excel = scenario("trial-excel")
        assertMatches(excel, TrialBalanceExportRules.excel(trialRows, totals("balanced"), stamp(excel), rtl = false))
        assertArrayEquals(
            Base64.getDecoder().decode(fixture["rtl"]!!.jsonObject["trial"]!!.jsonPrimitive.content),
            TrialBalanceExportRules.excel(trialRows, totals("balanced"), stamp(excel)).bytes,
        )
        val slash = scenario("trial-excel-slash")
        assertMatches(slash, TrialBalanceExportRules.excel(trialRows, totals("balanced"), stamp(slash, "slash"), rtl = false))
        val pdf = scenario("trial-pdf")
        assertMatches(pdf, TrialBalanceExportRules.pdf(trialRows, totals("unbalanced"), stamp(pdf), escape = false))
        val balanced = scenario("trial-pdf-balanced")
        assertMatches(balanced, TrialBalanceExportRules.pdf(trialRows, totals("balanced"), stamp(balanced), escape = false))
        val native = TrialBalanceExportRules.pdf(trialRows, totals("balanced"), stamp(balanced)).bytes.decodeToString()
        assertEquals(str(balanced, "text")!!.replace("<td>  حقوق & مزایا</td>", "<td>  حقوق &amp; مزایا</td>"), native)
    }

    @Test
    fun flattenIsTheRealFOfTq() {
        fun row(o: JsonObject): TrialBalanceRow = TrialBalanceRow(
            id = str(o, "id")!!, name = str(o, "name")!!, code = str(o, "code"), level = o["level"]!!.jsonPrimitive.longOrNull!!.toInt(), group = "",
            icon = null, totalDebits = long(o, "totalDebits"), totalCredits = long(o, "totalCredits"), debitBalance = long(o, "debitBalance"),
            creditBalance = long(o, "creditBalance"), account = null, children = (o["children"] as? JsonArray)?.map { row(it.jsonObject) }.orEmpty(),
            invalidAmount = false,
        )
        val tree = fixture["trialTree"]!!.jsonArray.map { row(it.jsonObject) }
        assertEquals(trialRows, TrialBalanceExportRules.flatten(tree))
    }

    @Test
    fun voTrimsTablesHtmlDuplicatesAndKeepsTwentyFiveRecords() {
        val s = scenario("vo-trim")
        val seed = buildSeed()
        val file = TrialBalanceExportRules.excel(trialRows, totals("balanced"), stamp(s), rtl = false)
        assertEquals(s["stored"], parsed(ExportedFilesWriteMapper.prepend(seed, file.record)))
        assertEquals(25, s["stored"]!!.jsonArray.size)
    }

    /** همان بایگانی ۲۶ قلمی مولد (هم‌شناسه، جدول ۳۰ ردیفی، HTML بلند، tableData غیرآرایه، کلید ناشناخته). */
    private fun buildSeed(): String {
        val items = (0 until 26).map { i ->
            val m = LinkedHashMap<String, JsonElement>()
            m["id"] = JsonPrimitive("exp-old-$i"); m["title"] = JsonPrimitive("قدیمی $i"); m["filename"] = JsonPrimitive("old_$i.xlsx")
            m["fileType"] = JsonPrimitive(if (i % 2 == 1) "pdf" else "excel"); m["reportType"] = JsonPrimitive("balances")
            m["createdAt"] = JsonPrimitive("۱ آذر ۱۴۰۵، ۱۰:۰۰"); m["timestamp"] = JsonPrimitive(1760000000000L + i); m["sizeFormatted"] = JsonPrimitive("۲ کیلوبایت")
            when (i) {
                1 -> m["tableData"] = JsonArray((0 until 30).map { r -> JsonObject(linkedMapOf("ردیف" to JsonPrimitive("${r + 1}"), "مقدار" to JsonPrimitive("v$r"))) })
                2 -> m["contentHtml"] = JsonPrimitive("<p>" + "ا".repeat(25001) + "</p>")
                3 -> { m["contentHtml"] = JsonPrimitive("<p>کوتاه</p>"); m["unknownKey"] = LegacyJson.parseToJsonElement("{\"nested\":[1,2.5,null,true]}") }
                4 -> m["id"] = JsonPrimitive("exp-$now")
                5 -> m["tableData"] = kotlinx.serialization.json.JsonNull
            }
            JsonObject(m)
        }
        return JsonArray(items).toString()
    }

    private val archiveSeed: String get() = fixture["archiveSeed"]!!.toString()

    @Test
    fun deleteOneAndClearAllMatchTheArchiveActions() {
        val html = archive("delete-html")
        assertEquals(html["stored"], parsed(ExportedFilesWriteMapper.delete(archiveSeed, 0)))
        assertEquals(listOf("فایل «گزارش مانده حساب‌ها (PDF)» از بایگانی خروجی‌ها حذف شد."), html["toasts"]!!.jsonArray.map { it.jsonPrimitive.content })
        assertEquals(html["toasts"]!!.jsonArray[0].jsonPrimitive.content, ExportFileRules.deleted("گزارش مانده حساب‌ها (PDF)"))
        // B141: WebView «بی‌شناسه ۱» را با `id !== undefined` حذف می‌کند و «بی‌شناسه ۲» هم می‌رود؛ Native فقط همان قلم.
        val idless = archive("delete-idless")
        assertEquals(4, idless["stored"]!!.jsonArray.size)
        val native = parsed(ExportedFilesWriteMapper.delete(archiveSeed, 4))!!.jsonArray
        assertEquals(5, native.size)
        assertEquals("بی‌شناسه ۲", native[4].jsonObject["title"]!!.jsonPrimitive.content)
        assertEquals(idless["stored"], JsonArray(native.take(4)))
        assertNull(ExportedFilesWriteMapper.delete(archiveSeed, 6))
        val clear = archive("clear-all")
        assertNull(clear["stored"].takeUnless { it is kotlinx.serialization.json.JsonNull })
        assertEquals(clear["toasts"]!!.jsonArray[0].jsonPrimitive.content, ExportFileRules.CLEARED)
    }

    @Test
    fun saveMatchesTheArchiveSaveAction() {
        for (name in listOf("save-html", "save-table", "save-bare", "save-table-types")) {
            val a = archive(name)
            val index = a["index"]!!.jsonPrimitive.longOrNull!!.toInt()
            val source = ExportedFilesWriteMapper.saveSource(archiveSeed, index)!!
            for (plan in listOf(ExportFileRules.savePlan(source, webView = true), ExportFileRules.savePlan(source))) {
                assertEquals(name, str(a, "filename"), plan.filename)
                assertEquals(name, str(a, "mime"), plan.mime)
                assertEquals(name, str(a, "text"), plan.bytes?.decodeToString())
            }
            assertEquals(name, a["toasts"]!!.jsonArray.single().jsonPrimitive.content, ExportFileRules.savePlan(source, webView = true).toast)
            // B142: بی محتوا Native ادعای ذخیره نمی‌کند؛ با محتوا پیام همان WebView است.
            val native = ExportFileRules.savePlan(source).toast
            if (name == "save-bare") {
                assertEquals("محتوای فایل «bare.xlsx» در بایگانی موجود نیست؛ هیچ فایلی ذخیره نشد.", native)
                assertNull(ExportFileRules.savePlan(source).bytes)
            } else {
                assertEquals(name, a["toasts"]!!.jsonArray.single().jsonPrimitive.content, native)
            }
        }
    }

    @Test
    fun sizeLabelsAndCreatedAtMatchHoAndZn() {
        fixture["sizes"]!!.jsonArray.forEach { p ->
            assertEquals(p.jsonArray[1].jsonPrimitive.content, ExportFileRules.sizeLabel(p.jsonArray[0].jsonPrimitive.longOrNull!!))
        }
        val expected = fixture["createdAt"]!!.jsonArray.map { it.jsonArray[1].jsonPrimitive.content }
        assertEquals(
            expected,
            listOf(
                ExportFileRules.createdAt(1405, 1, 1, 0, 5), ExportFileRules.createdAt(1405, 10, 8, 23, 59),
                ExportFileRules.createdAt(1405, 12, 29, 13, 7), ExportFileRules.createdAt(1404, 10, 8, 12, 50),
            ),
        )
    }

    @Test
    fun xlsxWriterEscapesLikeSheetJs() {
        assertEquals("x&quot;y&apos;z\n\t_x0001_ &lt;&gt;&amp;_x000d_", XlsxSheetWriter.escape("x\"y'z\n\t\u0001 <>&\r"))
        assertEquals(listOf("A", "Z", "AA", "AZ", "BA"), listOf(0, 25, 26, 51, 52).map(XlsxSheetWriter::column))
    }
}
