package com.maymoney.app.transactions

import com.maymoney.app.data.mapper.LinkedCancelApplier
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.LinkedCancelDialog
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.transactions.LinkedDocumentRules
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * لغو سند وابسته (فاز C، C-1b) در برابر **کد واقعی اسکریپت 201**: بخش `cancels` فیکسچر `js-linked-documents-fixtures.json`
 * (`tools/js/native-linked-documents-fixtures.cjs`) برای هر سند، `showCancelDialog` (عنوان، شرح، ردیف مرجع، دکمه) و
 * `cancelLinkedDocument` (موفق/ناموفق و آرایهٔ اسناد پس از لغو) را دارد: اصلاحیه، رسیدهای برگشت وجه جزئی/کامل (شمارهٔ فارسی)،
 * چک برگشتی با اصلاحیه (بازگشت به «در جریان»)، چک تسویه‌شده با حساب جایگزین، سند وابستهٔ پیوست‌دار و رسید چک مسترد.
 * Native: [LinkedDocumentRules.cancelDialog] + [LinkedDocumentRules.cancelPlan] + [LinkedCancelApplier] و حذف همان سند.
 */
class LinkedCancelRulesTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/transactions/js-linked-documents-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject["cancels"]!!.jsonObject
    }

    private fun parse(list: List<JsonObject>): List<Transaction> = list.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o, i) }

    private val items by lazy { parse(fixture["transactions"]!!.jsonArray.map { it.jsonObject }) }

    /** سند پس از لغو با همان نگاشت JSON (ترتیب کلیدها مهم نیست، مثل مقایسهٔ شیء). */
    private fun normalized(list: List<Transaction>): List<JsonObject> = list.mapIndexed { i, t -> TransactionJsonMapper.toJson(t.copy(position = i)) }

    @Test
    fun cancelDialogAndResultMatchScript201() {
        val results = fixture["results"]!!.jsonArray
        assertEquals(items.size, results.size)
        var cancelled = 0
        results.forEachIndexed { index, element ->
            val r = element.jsonObject
            val child = items[index]
            assertEquals(r["id"]!!.jsonPrimitive.content, child.id?.text)
            val parents = LinkedDocumentRules.parentsFor(child, items, TransactionExtraFields::references)
            val dialog = r["dialog"]!!.takeUnless { it is JsonNull }?.jsonObject
            if (dialog == null) {
                assertEquals("parents #$index", emptyList<Transaction>(), parents)
            } else {
                val expected = LinkedCancelDialog(
                    dialog["title"]!!.jsonPrimitive.content,
                    dialog["description"]!!.jsonPrimitive.content,
                    dialog["reference"]!!.jsonPrimitive.content,
                    dialog["confirm"]!!.jsonPrimitive.content,
                )
                assertEquals("dialog #$index", expected, LinkedDocumentRules.cancelDialog(child, parents, items, TransactionExtraFields::references))
            }
            val plan = LinkedDocumentRules.cancelPlan(child, items, TransactionExtraFields::references)
            val ok = r["ok"]!!.jsonPrimitive.boolean
            if (!ok) {
                assertNull("plan #$index", plan)
                return@forEachIndexed
            }
            assertNotNull("plan #$index", plan)
            cancelled++
            val changes = plan!!.parents.associateBy { it.position }
            val after = items.filter { it.position != plan.childPosition }.map { t -> changes[t.position]?.let { LinkedCancelApplier.apply(t, it) } ?: t }
            val expected = parse(r["after"]!!.jsonArray.map { it.jsonObject })
            assertEquals("after #$index", normalized(expected), normalized(after))
        }
        // اصلاحیه، دو رسید برگشت وجه، رسید لباس، اصلاحیهٔ چک، پیوست چک تسویه‌شده، پیوست میانی و رسید چک.
        assertEquals(true, cancelled >= 6)
    }

    @Test
    fun faLocaleGroupsLikeToLocaleString() {
        assertEquals("۳۰۰٬۰۰۰", LinkedDocumentRules.faLocale(300_000))
        assertEquals("۱٬۰۰۰", LinkedDocumentRules.faLocale(1_000))
        assertEquals("۰", LinkedDocumentRules.faLocale(0))
    }
}
