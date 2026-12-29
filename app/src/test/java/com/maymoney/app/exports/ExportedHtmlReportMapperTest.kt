package com.maymoney.app.exports

import com.maymoney.app.data.mapper.ExportedHtmlReportMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.ExportedHtmlMeta
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * فاز C (C-9b بخش ۲): نمایشگر بایگانی گزارش‌های HTML هر سه سازندهٔ واقعی 067 را می‌خواند (`contentHtml` fixture
 * `exports/js-export-fixtures.json`): `K$` مانده‌ها (رنگ آبی، بی کادر اطلاعات، نام پررنگ، رنگ مانده در هر ردیف، متن خام «<ماهانه>»)،
 * `Y$` ترازنامهٔ آزمایشی (رنگ فیروزه‌ای، کادر با «نامتوازن» قرمز، سرستون دوسطری rowspan/colspan، ردیف «جمع کل» colspan ۳) و `W$`
 * صورتحساب (کادر اطلاعات + کادر جمع‌ها پس از جدول).
 */
class ExportedHtmlReportMapperTest {
    private val fixture: JsonObject = LegacyJson.parseToJsonElement(
        ExportedHtmlReportMapperTest::class.java.getResourceAsStream("/exports/js-export-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject

    private fun html(name: String): String =
        fixture["scenarios"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content == name }["text"]!!.jsonPrimitive.content

    @Test
    fun balancesPdf() {
        val r = ExportedHtmlReportMapper.parse(html("balances-pdf"))!!
        assertEquals("گزارش مانده تفکیکی سرفصل حساب‌ها", r.title)
        assertEquals(0xFF0284C7, r.titleColor)
        assertEquals(0xFF0284C7, r.accentColor)
        assertEquals("My Money · تاریخ: ۱۴۰۵/۰۹/۲۲ · واحد پول: ریال", r.subtitle)
        assertTrue(r.meta.isEmpty() && r.totals.isEmpty())
        assertEquals(listOf("ردیف", "کد", "نام حساب", "گروه حساب", "مانده", "وضعیت"), r.headerRows.single().map { it.text })
        assertEquals(8, r.rows.size)
        val first = r.rows[0]
        assertEquals(listOf("۱", "۱۰۰۱", "ملت", "bank", "۱۶۴،۷۱۹،۰۰۰", "بدهکار"), first.map { it.text })
        assertTrue(first[2].bold)
        assertEquals("center", first[0].align)
        assertEquals("left", first[4].align)
        assertEquals(0xFF059669, first[4].color)
        assertTrue(first[4].mono && first[4].bold && first[1].mono)
        assertEquals(0xFFE11D48, r.rows[1][4].color)
        // متن خام WebView (B140 در WebView): «<ماهانه>» برچسب HTML نیست و مثل مرورگر می‌ماند.
        assertEquals("حقوق & مزایا <ماهانه>", r.rows[4][2].text)
        assertTrue(r.footer.startsWith("گزارش رسمی مانده حساب‌ها استخراج‌شده از My Money"))
    }

    @Test
    fun trialPdf() {
        val r = ExportedHtmlReportMapper.parse(html("trial-pdf"))!!
        assertEquals(0xFF0D9488, r.titleColor)
        assertEquals("My Money · تاریخ تهیه: ۱۴۰۵/۰۹/۲۲", r.subtitle)
        assertEquals(listOf(ExportedHtmlMeta("تعداد حساب‌ها", "۴"), ExportedHtmlMeta("واحد پول", "ریال"), ExportedHtmlMeta("وضعیت تراز", "نامتوازن", 0xFFE11D48)), r.meta)
        assertEquals(2, r.headerRows.size)
        assertEquals(listOf(2, 2, 2, 1, 1), r.headerRows[0].map { it.rowspan })
        assertEquals(listOf(1, 1, 1, 2, 2), r.headerRows[0].map { it.colspan })
        assertEquals(listOf("گردش بدهکار", "گردش بستانکار", "مانده بدهکار", "مانده بستانکار"), r.headerRows[1].map { it.text })
        val total = r.rows.last()
        assertEquals("جمع کل", total[0].text)
        assertEquals(3, total[0].colspan)
        assertTrue(total.all { it.total && it.bold })
        assertEquals(0xFF059669, total[3].color)
        assertEquals(5, r.rows.size)
        assertTrue(r.totals.isEmpty())
        val balanced = ExportedHtmlReportMapper.parse(html("trial-pdf-balanced"))!!
        assertEquals(ExportedHtmlMeta("وضعیت تراز", "کاملاً متوازن ✓", 0xFF059669), balanced.meta[2])
    }

    @Test
    fun statementPdf() {
        val r = ExportedHtmlReportMapper.parse(html("statement-share-real"))!!
        assertEquals(0xFF059669, r.titleColor)
        assertEquals("My Money · صورتحساب:", r.subtitle)
        assertEquals("صندوق <اصلی> & فرعی", r.subtitleStrong)
        assertEquals(listOf("حساب", "تاریخ گزارش", "تعداد تراکنش‌ها", "واحد پول"), r.meta.map { it.key })
        assertEquals(listOf("جمع بدهکار", "جمع بستانکار", "مانده نهایی"), r.totals.map { it.key })
        assertEquals(0xFF059669, r.totals[2].color)
        assertEquals(8, r.headerRows.single().size)
        assertEquals(3, r.rows.size)
        assertTrue(r.rows[0][7].bold)
        assertNull(ExportedHtmlReportMapper.parse("<p>x</p>"))
    }
}
