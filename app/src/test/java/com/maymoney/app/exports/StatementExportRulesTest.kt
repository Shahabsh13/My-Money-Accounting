package com.maymoney.app.exports

import com.maymoney.app.data.mapper.ExportedFilesWriteMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.ExportStamp
import com.maymoney.app.domain.model.StatementExportItem
import com.maymoney.app.domain.model.StatementExportTotals
import com.maymoney.app.domain.usecase.exports.StatementExportRules
import java.util.Base64
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * خروجی‌های «گزارش صورتحساب» (فاز C، C-9b بخش ۲) در برابر **کد واقعی** 067 (`G$`، `W$`، `window.__hesabnoShareOrExportStatement` با
 * کلیپ‌بورد ساختگی، روی اقلام هم‌شکل `$e` صفحهٔ `mS`): fixture `exports/js-export-fixtures.json` از `tools/js/native-export-fixtures.cjs`.
 * با همهٔ پرچم‌های اصلاح false بایت‌های xlsx، متن HTML، رکورد، بایگانی و متن خلاصه دقیقاً برابر WebView‌اند؛ اصلاح‌های Native (B139 راست‌به‌چپ،
 * B140 گریز HTML، B143 ماندهٔ منفی، B144 جمع‌های واقعی، B145 ستون‌ها و مبلغ از گردش واقعی) واگرایی صریح‌اند.
 */
class StatementExportRulesTest {
    private val fixture: JsonObject = LegacyJson.parseToJsonElement(
        StatementExportRulesTest::class.java.getResourceAsStream("/exports/js-export-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject

    private val now = fixture["now"]!!.jsonPrimitive.longOrNull!!
    private val today = fixture["today"]!!.jsonPrimitive.content

    private fun scenario(name: String): JsonObject = fixture["scenarios"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content == name }

    private fun str(o: JsonObject, k: String): String? = (o[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content

    private fun num(o: JsonObject, k: String): Long? = (o[k] as? JsonPrimitive)?.longOrNull

    private fun items(key: String): List<StatementExportItem> = fixture[key]!!.jsonArray.map { it.jsonObject }.map { o ->
        StatementExportItem(
            id = str(o, "id"), documentNumber = str(o, "documentNumber"), date = str(o, "date"), title = str(o, "title"), description = str(o, "description"),
            category = str(o, "category"), to = str(o, "to"), from = str(o, "from"), type = str(o, "type"),
            isDebit = (o["isDebit"] as? JsonPrimitive)?.booleanOrNull == true, isCredit = (o["isCredit"] as? JsonPrimitive)?.booleanOrNull == true,
            amount = num(o, "amount"), debit = num(o, "debit") ?: 0L, credit = num(o, "credit") ?: 0L, runningBalance = num(o, "runningBalance"), notes = str(o, "notes"),
        )
    }

    private val mS = items("statementItems")
    private val amountItems = items("statementAmountItems")

    private fun stamp(s: JsonObject, format: String? = null) = ExportStamp(now, str(s["record"]!!.jsonObject, "createdAt")!!, today, format)

    private fun totals(s: JsonObject): StatementExportTotals = s["totals"]!!.jsonObject.let { StatementExportTotals(num(it, "totalDebit"), num(it, "totalCredit"), num(it, "finalBalance")) }

    private fun parsed(raw: String?): JsonElement? = raw?.let { LegacyJson.parseToJsonElement(it) }

    private fun assertMatches(s: JsonObject, file: ExportFile) {
        assertEquals(str(s, "filename"), file.filename)
        assertEquals(str(s, "mime"), file.mime)
        assertArrayEquals(Base64.getDecoder().decode(str(s, "base64")), file.bytes)
        assertEquals(s["record"], parsed(ExportedFilesWriteMapper.toJson(file.record).toString()))
        assertEquals(s["stored"], parsed(ExportedFilesWriteMapper.prepend(null, file.record)))
    }

    @Test
    fun statementExcelIsByteIdenticalToGDollarWithFixesOff() {
        val s = scenario("statement-excel")
        assertMatches(s, StatementExportRules.excel("بانک ملت", mS, stamp(s), rtl = false, signed = false, columns = false))
        val slash = scenario("statement-excel-slash")
        assertMatches(slash, StatementExportRules.excel("بانک/ملت:*?", amountItems, stamp(slash, "slash"), rtl = false, signed = false, columns = false))
    }

    @Test
    fun statementPdfAndShareMatchWDollarWithFixesOff() {
        for (name in listOf("statement-share", "statement-share-real")) {
            val s = scenario(name)
            val list = if (name == "statement-share") mS else amountItems
            val out = StatementExportRules.share(str(s, "account")!!, list, totals(s), stamp(s), escape = false, signed = false, columns = false)
            assertMatches(s, out.file)
            assertEquals(name, str(s, "summary"), out.summary)
            assertEquals(name, s["clipboard"]!!.jsonArray.single().jsonPrimitive.content, out.summary)
        }
        val bare = scenario("statement-pdf-no-totals")
        assertMatches(bare, StatementExportRules.pdf("بانک ملت", amountItems, null, stamp(bare), escape = false, signed = false, columns = false))
    }

    @Test
    fun nativeFixesB139ToB145() {
        val s = scenario("statement-share")
        val st = stamp(s)
        // B145: ستون‌ها از گردش واقعی؛ B143: ماندهٔ منفی با «-».
        val row = StatementExportRules.rows(mS, null)[1].toMap()
        assertEquals("۰", row["بدهکار (افزایش)"])
        assertEquals("۳،۵۰۰،۰۰۰", row["بستانکار (کاهش)"])
        assertEquals("-۲،۵۰۰،۰۰۰", row["مانده پس از تراکنش"])
        val web = scenario("statement-excel")["record"]!!.jsonObject["tableData"]!!.jsonArray[1].jsonObject
        assertEquals("", web["بستانکار (کاهش)"]!!.jsonPrimitive.content)
        assertEquals("", web["مانده پس از تراکنش"]!!.jsonPrimitive.content)
        val transfer = StatementExportRules.rows(mS, null)[2].toMap()
        assertEquals("۱،۰۰۰،۰۰۰", transfer["بدهکار (افزایش)"])
        // B144: جمع‌های واقعی در PDF و خلاصه؛ B140: گریز HTML؛ B139: برگهٔ راست‌به‌چپ.
        val withAmount = mS.map { it.copy(amount = maxOf(it.debit, it.credit)) }
        val out = StatementExportRules.share("بانک <ملت>", withAmount, StatementExportTotals(46000000, 3507450, -2507200), st)
        val html = out.file.bytes.decodeToString()
        assertTrue(html.contains("<div><strong>جمع بدهکار:</strong> ۴۶،۰۰۰،۰۰۰ ریال</div>"))
        assertTrue(html.contains("<span style=\"font-weight: bold; color: #059669;\">-۲،۵۰۷،۲۰۰ ریال</span>"))
        assertTrue(html.contains("<td>خرید &lt;لوازم&gt; &amp; ابزار</td>"))
        assertTrue(html.contains("<title>صورتحساب بانک &lt;ملت&gt;</title>"))
        assertFalse(html.contains("<td style=\"text-align: left; font-family: monospace; font-weight: bold;\"></td>"))
        assertTrue(out.summary.contains("➕ جمع بدهکار/ورودی: ۴۶،۰۰۰،۰۰۰ ریال"))
        assertTrue(out.summary.contains("💰 مانده نهایی: -۲،۵۰۷،۲۰۰ ریال"))
        assertTrue(out.summary.endsWith("۵) ۱۴۰۵/۰۹/۰۱ · واریز حقوق · ۴۵،۰۰۰،۰۰۰ ریال"))
        assertEquals("صورتحساب بانک <ملت> (PDF)", out.file.record.title)
        assertEquals("صورتحساب_بانک _ملت__1405-09-22.pdf.html", out.file.filename)
        assertTrue(StatementExportRules.excel("بانک ملت", mS, st).bytes.decodeToString().contains("rightToLeft=\"1\""))
        assertEquals("خروجی اکسل صورتحساب «بانک ملت» در فایل‌های خروجی ذخیره و دانلود شد ✓", StatementExportRules.toast("بانک ملت", false))
    }
}
