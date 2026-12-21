package com.maymoney.app.transactions

import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.usecase.transactions.LinkedDocumentRules
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قفل اسناد مرتبط (فاز C، C-1) در برابر **کد واقعی اسکریپت 201**: `js-linked-documents-fixtures.json` با
 * `tools/js/native-linked-documents-fixtures.cjs` از توابع خالص همان فایل ساخته شده است (اصلاحیه، رسید برگشت وجه با شمارهٔ
 * فارسی، پرداخت جایگزین چک، ارجاع آرایه/شیء، شمارهٔ ۰، شناسهٔ رشته‌ای، کلیدهای غیرمرجع `loanId`).
 */
class LinkedDocumentRulesTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/transactions/js-linked-documents-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }

    private val items by lazy { fixture["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) } }

    @Test
    fun linkedDocumentsParentsAndLabelsMatchScript201() {
        val cases = fixture["cases"]!!.jsonArray
        assertEquals(items.size, cases.size)
        cases.forEachIndexed { index, element ->
            val c = element.jsonObject
            val t = items[index]
            assertEquals(c["id"]!!.jsonPrimitive.content, t.id?.text)
            val doc = c["documentNumber"]!!.takeUnless { it is JsonNull }?.jsonPrimitive?.content
            assertEquals("documentNumber #$index", doc, LinkedDocumentRules.documentNumber(t)?.text)
            val linked = LinkedDocumentRules.linkedDocuments(t, items, TransactionExtraFields::references).map { it.id?.text }
            assertEquals("linked #$index", c["linked"]!!.jsonArray.map { it.jsonPrimitive.content }, linked)
            val parents = LinkedDocumentRules.parentsFor(t, items, TransactionExtraFields::references).map { it.id?.text }
            assertEquals("parents #$index", c["parents"]!!.jsonArray.map { it.jsonPrimitive.content }, parents)
            assertEquals("label #$index", c["linkedLabel"]!!.jsonPrimitive.content, LinkedDocumentRules.linkedLabel(t, TransactionExtraFields.references(t)))
            val resolution = c["resolutionAccount"]!!.takeUnless { it is JsonNull }?.jsonPrimitive?.content
            assertEquals("resolution #$index", resolution, TransactionExtraFields.references(t).resolutionAccount)
        }
    }

    @Test
    fun sameReferenceMatchesScript201() {
        for (e in fixture["same"]!!.jsonArray) {
            val o = e.jsonObject
            val a = o["a"]!!.jsonPrimitive.content
            val b = o["b"]!!.jsonPrimitive.content
            assertEquals("$a ~ $b", o["equal"]!!.jsonPrimitive.boolean, LinkedDocumentRules.sameReference(a, b))
        }
    }

    @Test
    fun lockShowsTheNoticeOfShowNotice() {
        val byId = items.associateBy { it.id?.text }
        // سند ۷ دو سند پیوست دارد (آرایه و شیء): «این سند، سند پیوست دارد» با دو ردیف «سند مرتبط #N».
        val seven = LinkedDocumentRules.lock(byId["1007"]!!, items, TransactionExtraFields::references)!!
        assertEquals("این سند، سند پیوست دارد", seven.title)
        assertEquals(listOf("سند مرتبط #8", "سند مرتبط #9"), seven.lines)
        assertNull(seven.resolutionLine)
        assertEquals(0, seven.moreCount)
        // چک با حساب جایگزین: عنوان «پرداخت جایگزین» و ردیف «تسویه از حساب «صندوق»».
        val check = LinkedDocumentRules.lock(byId["1005"]!!, items, TransactionExtraFields::references)!!
        assertEquals("این سند پرداخت جایگزین دارد", check.title)
        assertEquals(listOf("پرداخت جایگزین #6"), check.lines)
        assertEquals("تسویه از حساب «صندوق»", check.resolutionLine)
        // اصلاحیه و رسید برگشت وجه (پیوست‌ها) و سند آزاد قفل نیستند.
        assertNull(LinkedDocumentRules.lock(byId["1002"]!!, items, TransactionExtraFields::references))
        assertNull(LinkedDocumentRules.lock(byId["1014"]!!, items, TransactionExtraFields::references))
        assertTrue(LinkedDocumentRules.lock(byId["1001"]!!, items, TransactionExtraFields::references)!!.lines.single().startsWith("سند اصلاحی #2"))
    }
}
