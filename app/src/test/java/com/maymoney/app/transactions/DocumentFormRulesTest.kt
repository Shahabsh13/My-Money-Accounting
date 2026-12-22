package com.maymoney.app.transactions

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.TransactionLegMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.CompoundLegDraft
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LinkedCancelRefund
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.usecase.transactions.AddTransactionRules
import com.maymoney.app.domain.usecase.transactions.AddTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.AttachmentRules
import com.maymoney.app.domain.usecase.transactions.CompoundDocumentRules
import com.maymoney.app.domain.usecase.transactions.CorrectionDocumentRules
import com.maymoney.app.domain.usecase.transactions.TransactionEditRules
import com.maymoney.app.domain.usecase.transactions.TransactionMoreOptionsRules
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * فرم سند فاز C برش C-2 در برابر **کد واقعی WebView**: `js-document-form-fixtures.json` با `tools/js/native-document-form-fixtures.cjs`
 * از `Vq`/`Te`/`ie` (`067-inline.js`)، اسکریپت‌های 132/133 و `computeAttachmentId` (`000a`) ساخته شده است. اصلاح‌های فقط Native:
 * B60 (پیام ناترازی بی «تراز خودکار»)، B63 (شمارهٔ رسید)، B64 (تاریخ/زمان لاتین رسید)، B65 (سرفصل کلی در ردیف مرکب).
 */
class DocumentFormRulesTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/transactions/js-document-form-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    private val accounts: List<Account> by lazy { fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) } }
    private fun account(name: JsonElement?): Account? = name?.takeUnless { it is JsonNull }?.jsonPrimitive?.content?.let { n -> accounts.first { it.name == n } }
    private fun text(o: JsonObject, key: String): String? = o[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content

    private val money = AddTransactionUseCase::defaultMoney

    private fun legs(array: JsonElement?): List<CompoundLegDraft> = array!!.jsonArray.map {
        val o = it.jsonObject
        CompoundLegDraft(o["id"]!!.jsonPrimitive.content, account(o["account"]), o["amount"]!!.jsonPrimitive.long, text(o, "description").orEmpty())
    }

    private fun attachment(raw: String?): String? = AttachmentRules.finalValue(raw?.ifEmpty { null }) { AttachmentRules.refFor(it) }

    private fun compoundDraft(c: JsonObject) = TransactionDraft(
        type = text(c, "type")!!, party = null, wallet = null, amount = 0, date = text(c, "date"), description = text(c, "description").orEmpty(),
        feeEnabled = false, feeAmount = 0, compound = true, sources = legs(c["sources"]), destinations = legs(c["destinations"]),
        project = text(c, "project"), familyMember = text(c, "familyMember"), attachment = attachment(text(c, "attachment")),
    )

    @Test
    fun moneyMatchesZeInRial() {
        for (e in fixture["money"]!!.jsonArray) {
            val o = e.jsonObject
            assertEquals(o["text"]!!.jsonPrimitive.content, money(o["value"]!!.jsonPrimitive.long))
        }
    }

    @Test
    fun compoundValidationBalanceRecordAndShortcutMatchVq() {
        for (e in fixture["compound"]!!.jsonArray) {
            val c = e.jsonObject
            val name = c["name"]!!.jsonPrimitive.content
            val draft = compoundDraft(c)
            val webErrors = c["errors"]!!.jsonArray.map { it.jsonObject }
            val native = CompoundDocumentRules.validate(draft, accounts, money)
            val sums = c["sums"]!!.jsonObject
            val balance = CompoundDocumentRules.balance(draft, accounts)
            assertEquals(name, sums["ve"]!!.jsonPrimitive.long, balance.sourceTotal)
            assertEquals(name, sums["je"]!!.jsonPrimitive.long, balance.destinationTotal)
            assertEquals(name, sums["Me"]!!.jsonPrimitive.long, balance.difference)
            assertEquals(name, sums["Be"]!!.jsonPrimitive.boolean, balance.balanced)
            if (name.endsWith("-general")) {
                // B65: WebView ذخیره می‌کند (بی خطا) در حالی که تراز «ناتراز» است؛ Native خطای سرفصل کلی می‌دهد.
                assertTrue(name, webErrors.isEmpty())
                assertNotNull(c["record"]!!.takeUnless { it is JsonNull })
                val field = if (name.startsWith("income")) "compoundSourceDetailed" else "compoundDestDetailed"
                assertEquals(name, listOf(field), native.map { it.field })
                assertTrue(native.single().message.startsWith("سرفصل «"))
                continue
            }
            assertEquals(name, webErrors.map { it["field"]!!.jsonPrimitive.content }, native.map { it.field })
            webErrors.zip(native).forEach { (w, n) ->
                val webMessage = w["message"]!!.jsonPrimitive.content
                if (n.field == "compoundBalance") {
                    // B60: جملهٔ «تراز خودکار» حذف شد.
                    assertEquals(name, webMessage, CompoundDocumentRules.webViewUnbalancedMessage(kotlin.math.abs(balance.difference), money))
                    assertEquals(name, "سند مرکب تراز نیست (اختلاف: ${money(kotlin.math.abs(balance.difference))}).", n.message)
                    assertFalse(n.message.contains("تراز خودکار"))
                } else {
                    assertEquals(name, webMessage, n.message)
                }
            }
            val record = c["record"]!!.takeUnless { it is JsonNull }?.jsonObject ?: continue
            val editing = c["editing"]!!.takeUnless { it is JsonNull }?.jsonObject
            val built = if (editing != null) {
                CompoundDocumentRules.build(draft, editing["id"]!!.jsonPrimitive.long, editing["documentNumber"]!!.jsonPrimitive.long, text(editing, "time")!!, TODAY)
            } else {
                CompoundDocumentRules.build(draft, NOW, c["documentNumber"]!!.jsonPrimitive.long, TIME, TODAY)
            }
            assertEquals(name, record, TransactionJsonMapper.toJson(built))
            val shortcut = c["shortcutRecord"]!!.takeUnless { it is JsonNull }?.jsonObject ?: continue
            val nativeShortcut = TransactionMoreOptionsRules.compoundShortcut(draft, text(c, "shortcut").orEmpty(), built.title!!, NOW + 1, 0)
            assertEquals(name, shortcut, ShortcutJsonMapper.toJson(nativeShortcut))
        }
    }

    @Test
    fun simpleRecordKeepsProjectMemberAttachmentAndShortcutLikeXs() {
        for (e in fixture["simple"]!!.jsonArray) {
            val c = e.jsonObject
            val name = c["name"]!!.jsonPrimitive.content
            val fee = c["fee"]!!.jsonPrimitive.long
            val draft = TransactionDraft(
                type = text(c, "type")!!, party = account(c["party"]), wallet = account(c["wallet"]), amount = c["amount"]!!.jsonPrimitive.long,
                date = text(c, "date"), description = text(c, "description").orEmpty(), feeEnabled = fee > 0, feeAmount = fee,
                project = text(c, "project"), familyMember = text(c, "familyMember"), attachment = attachment(text(c, "attachment")),
            )
            assertTrue(name, AddTransactionRules.validate(draft, accounts).isEmpty())
            val built = AddTransactionRules.build(draft, NOW, c["documentNumber"]!!.jsonPrimitive.long, TIME, TODAY)
            assertEquals(name, c["record"]!!.jsonObject, TransactionJsonMapper.toJson(built))
            val shortcut = c["shortcutRecord"]!!.jsonObject
            val nativeShortcut = TransactionMoreOptionsRules.simpleShortcut(draft, text(c, "shortcut").orEmpty(), built.title!!, NOW + 1, 0)
            assertEquals(name, shortcut, ShortcutJsonMapper.toJson(nativeShortcut))
        }
    }

    @Test
    fun correctionTemplateMatchesTe() {
        for (e in fixture["templates"]!!.jsonArray) {
            val o = e.jsonObject
            val original = TransactionJsonMapper.fromJson(o["original"]!!.jsonObject, 0)
            val template = CorrectionDocumentRules.template(
                original, NOW, 31, TODAY, TIME, NOW,
                TransactionLegMapper.records(original.compoundSourcesJson), TransactionLegMapper.records(original.compoundDestinationsJson),
            )
            val json = TransactionJsonMapper.toJson(template)
            val normalized = JsonObject(
                json.mapValues { (key, value) ->
                    if ((key == "compoundSources" || key == "compoundDestinations") && value is JsonArray) {
                        JsonArray(value.map { leg ->
                            val l = leg.jsonObject
                            JsonObject(l.mapValues { (k, v) -> if (k == "id") JsonPrimitive(v.jsonPrimitive.content.substringBefore('-') + "-*") else v })
                        })
                    } else {
                        value
                    }
                },
            )
            assertEquals(original.title, o["template"]!!.jsonObject, normalized)
            // پیش‌پر فرم از قالب: شرح خالی (hasManualDescription false)، کارمزد فقط وقتی ناصفر.
            val prefill = TransactionEditRules.prefill(template, accounts)
            assertEquals("", prefill.description)
            assertEquals((original.feeAmount ?: 0) != 0L, prefill.feeEnabled)
        }
    }

    private val refundDocs: List<Transaction> by lazy {
        fixture["refund"]!!.jsonObject["documents"]!!.jsonArray.mapIndexed { i, e ->
            val o = JsonObject(e.jsonObject.filterKeys { it !in setOf("refundEntries", "relatedCorrection", "refundedTotal", "refundedTotalExcept901") })
            TransactionJsonMapper.fromJson(o, i)
        }
    }

    private fun keys(items: List<Transaction>) = items.map {
        TransactionListKey(it.position, it.id, it.documentNumber, it.date, it.time, it.type, it.amount, it.feeAmount, it.method, it.isReversal, false, null, null)
    }

    @Test
    fun refundHelpersMatchScripts132And133() {
        val refund = fixture["refund"]!!.jsonObject
        val docs = refundDocs
        refund["documents"]!!.jsonArray.forEachIndexed { i, e ->
            val o = e.jsonObject
            val t = docs[i]
            val entries = CorrectionDocumentRules.refundEntries(docs, t, TransactionExtraFields::references).map { it.id?.text }
            assertEquals("entries $i", o["refundEntries"]!!.jsonArray.map { it.jsonPrimitive.content }, entries)
            assertEquals("correction $i", o["relatedCorrection"]!!.jsonPrimitive.boolean, CorrectionDocumentRules.relatedCorrection(docs, t))
            assertEquals("total $i", o["refundedTotal"]!!.jsonPrimitive.long, CorrectionDocumentRules.refundedTotal(docs, t, TransactionExtraFields::references))
            val except = docs.first { it.id?.text == "901" }.position
            assertEquals("except $i", o["refundedTotalExcept901"]!!.jsonPrimitive.long,
                CorrectionDocumentRules.refundedTotal(docs, t, TransactionExtraFields::references, except))
        }
        val numbers = refund["docNumbers"]!!.jsonObject
        // B63: Native = قاعدهٔ 132 (شناسه‌های ≥ ۱e9 نادیده)؛ 133 در WebView شناسهٔ زمانی را می‌شمارد.
        assertEquals(numbers["webView132"]!!.jsonPrimitive.long, CorrectionDocumentRules.nextDocumentNumber(keys(docs)))
        assertEquals(numbers["webView133"]!!.jsonPrimitive.long.toDouble(), CorrectionDocumentRules.webViewFormDocumentNumber(keys(docs)), 0.0)
        assertTrue(CorrectionDocumentRules.nextDocumentNumber(keys(docs)) < 1_000_000_000L)
        assertEquals(numbers["webViewIe"]!!.jsonPrimitive.long, AddTransactionRules.nextDocumentNumber(keys(docs)))

        val (created, isNew) = CorrectionDocumentRules.ensureIncomeAccount(accounts, 5)
        assertTrue(isNew)
        val ensureNew = refund["ensureNew"]!!.jsonObject
        for (k in listOf("group", "code", "name", "picture")) assertEquals(k, text(ensureNew, k), AccountJsonMapper.toJson(created)[k]!!.jsonPrimitive.content)
        assertEquals(false, created.pinned)
        assertEquals(false, created.system)
        assertNull(created.parentId)
        val withRefund = accounts + AccountJsonMapper.fromJson(LegacyJson.parseToJsonElement("""{"id":77,"group":"income","code":"403","name":" برگشت  وجه","parentId":null}""").jsonObject, accounts.size)
        val (existing, existingNew) = CorrectionDocumentRules.ensureIncomeAccount(withRefund, 5)
        assertFalse(existingNew)
        assertEquals(refund["ensureExisting"]!!.jsonObject["id"]!!.jsonPrimitive.content, existing.id?.text)
        val taken = accounts + listOf(
            AccountJsonMapper.fromJson(LegacyJson.parseToJsonElement("""{"id":98,"group":"income","code":"403","name":"سود","parentId":6}""").jsonObject, 10),
            AccountJsonMapper.fromJson(LegacyJson.parseToJsonElement("""{"id":99,"group":"income","code":"404","name":"اجاره دریافتی","parentId":6}""").jsonObject, 11),
        )
        assertEquals(text(refund["ensureTaken"]!!.jsonObject, "code"), CorrectionDocumentRules.ensureIncomeAccount(taken, 5).first.code)

        val original = docs.first { it.id?.text == "900" }
        val second = docs.first { it.id?.text == "902" }
        assertEquals(text(refund, "groupOriginal"), CorrectionDocumentRules.refundCategoryGroup(original, TransactionExtraFields.references(original), accounts))
        assertEquals(text(refund, "groupSecond"), CorrectionDocumentRules.refundCategoryGroup(second, TransactionExtraFields.references(second), accounts))
    }

    @Test
    fun refundReceiptAndOriginalUpdateMatch133And132WithB63B64() {
        val refund = fixture["refund"]!!.jsonObject
        val docs = refundDocs
        val original = docs.first { it.id?.text == "900" }
        val income = CorrectionDocumentRules.ensureIncomeAccount(accounts, 555).first
        val group = CorrectionDocumentRules.refundCategoryGroup(original, TransactionExtraFields.references(original), accounts)
        val docNumber = CorrectionDocumentRules.nextDocumentNumber(keys(docs))
        val receipt = CorrectionDocumentRules.receipt(original, 4242, docNumber, income, group, 200000, "1405/10/01", TODAY, TIME, "  واریز  جزئی ")
        val web = refund["receipt"]!!.jsonObject
        val json = TransactionJsonMapper.toJson(receipt)
        for (k in listOf("title", "category", "type", "method", "account", "project", "description", "refundCategoryGroup")) {
            assertEquals(k, text(web, k), json[k]?.jsonPrimitive?.content)
        }
        assertEquals(web["amount"]!!.jsonPrimitive.long, receipt.amount)
        assertEquals(web["hasManualDescription"]!!.jsonPrimitive.boolean, receipt.hasManualDescription)
        assertEquals(true, receipt.isReversal)
        assertEquals(true, receipt.isRefundReceipt)
        assertEquals(text(web, "reversalOfDocNumber"), receipt.reversalOfDocNumber?.text)
        // B64: WebView «۱۴۰۵/۱۰/۰۱» و «۱۲:۳۴:۵۶»؛ Native لاتین و lh().
        assertEquals("۱۴۰۵/۱۰/۰۱", text(web, "date"))
        assertEquals("1405/10/01", receipt.date)
        assertEquals(TIME, receipt.time)
        assertEquals(TODAY, CorrectionDocumentRules.receipt(original, 1, 1, income, group, 1, null, TODAY, TIME, "").date)
        // B63: شمارهٔ رسید Native کوچک می‌ماند.
        assertEquals("1766300000001", text(web, "documentNumber"))
        assertEquals(docNumber.toString(), receipt.documentNumber?.text)

        val existing = CorrectionDocumentRules.refundEntries(docs, original, TransactionExtraFields::references)
        val partial = CorrectionDocumentRules.originalChange(original, existing + receipt)
        val webPartial = refund["originalAfterPartial"]!!.jsonObject
        assertEquals(LinkedCancelRefund.Set(webPartial["refundAmount"]!!.jsonPrimitive.long, text(webPartial, "refundStatus")!!), partial.refund)
        assertNull(partial.reversedByDocNumber)
        val full = CorrectionDocumentRules.receipt(original, 4343, docNumber, income, group, 700000, "", TODAY, TIME, "")
        val fullChange = CorrectionDocumentRules.originalChange(original, existing + full)
        val webFull = refund["originalAfterFull"]!!.jsonObject
        assertEquals(LinkedCancelRefund.Set(webFull["refundAmount"]!!.jsonPrimitive.long, text(webFull, "refundStatus")!!), fullChange.refund)
        assertEquals(LegacyId(docNumber.toString(), true), fullChange.reversedByDocNumber)

        val receipt901 = docs.first { it.id?.text == "901" }
        val edited = CorrectionDocumentRules.editedReceipt(receipt901, original, income, group, 450000)
        val webEdited = refund["edited"]!!.jsonObject
        assertEquals(webEdited["amount"]!!.jsonPrimitive.long, edited.amount)
        assertEquals(text(webEdited, "account"), edited.account)
        assertEquals(text(webEdited, "category"), edited.category)
        assertEquals(text(webEdited, "refundCategoryGroup"), edited.refundCategoryGroup)
    }

    @Test
    fun refundValidationAndTabsFollowB61B62() {
        val docs = refundDocs
        val refs = TransactionExtraFields::references
        val original = docs.first { it.id?.text == "900" }
        val context = CorrectionDocumentRules.context(original, docs, refs)
        assertEquals(700000, context.remaining)
        assertTrue(context.refundEnabled)
        assertFalse("B62: receipts exist ⇒ «اصلاح سند» locked", context.correctionEnabled)
        assertTrue(context.startInRefund)
        assertEquals("بانک ملت", context.accountName)
        val income = docs.first { it.type == "income" && it.isReversal != true }
        assertFalse("B61: no refund tab for an income document", CorrectionDocumentRules.context(income, docs, refs).refundEnabled)
        val check = docs.first { it.method == "check" }
        assertFalse(CorrectionDocumentRules.refundable(check))
        assertEquals("مبلغ برگشتی را وارد کنید.", CorrectionDocumentRules.validateNew(original, docs, refs, 0))
        assertEquals("مبلغ از مانده قابل برگشت بیشتر است.", CorrectionDocumentRules.validateNew(original, docs, refs, 700001))
        assertNull(CorrectionDocumentRules.validateNew(original, docs, refs, 700000))
        assertEquals("سند پرداختی اصلی پیدا نشد.", CorrectionDocumentRules.validateNew(income, docs, refs, 1))
        val second = docs.first { it.id?.text == "902" }
        assertEquals("این سند قبلاً با سند اصلاحی بسته شده است.", CorrectionDocumentRules.validateNew(second, docs, refs, 1))
        val receipt901 = docs.first { it.id?.text == "901" }
        assertNull(CorrectionDocumentRules.validateEdit(original, receipt901, docs, refs, 1000000))
        assertEquals("مبلغ از ماندهٔ قابل برگشت بیشتر است.", CorrectionDocumentRules.validateEdit(original, receipt901, docs, refs, 1000001))
        val fresh = original.copy(position = 99, documentNumber = LegacyId("99", true))
        assertTrue(CorrectionDocumentRules.context(fresh, docs, refs).correctionEnabled)
        assertFalse(CorrectionDocumentRules.context(fresh, docs, refs).startInRefund)
    }

    @Test
    fun attachmentIdsMatchComputeAttachmentId() {
        for (e in fixture["attachmentIds"]!!.jsonArray) {
            val o = e.jsonObject
            val raw = o["value"]!!.jsonPrimitive.content
            val value = if (raw.startsWith("x*")) "x".repeat(raw.substring(2).toInt()) else raw
            assertEquals(raw, o["id"]!!.jsonPrimitive.content, AttachmentRules.computeId(value))
        }
        assertEquals("attref:" + AttachmentRules.computeId("data:a"), AttachmentRules.refFor(" data:a "))
        assertEquals("att_1_ab", AttachmentRules.sanitizeId("attref:att_1_ab!@"))
        assertEquals(1000 to 500, AttachmentRules.scaledSize(2000, 1000))
        assertEquals(375 to 1000, AttachmentRules.scaledSize(600, 1600))
        assertTrue(AttachmentRules.shouldCompress("data:image/jpeg;" + "a".repeat(60001)))
        assertFalse(AttachmentRules.shouldCompress("data:image/svg+xml;" + "a".repeat(70000)))
        // B66: مرجع حل‌نشده بی پیش‌نمایش ولی با برچسب می‌ماند و ذخیره آن را عوض نمی‌کند.
        assertEquals(null to AttachmentRules.LOADED_LABEL, AttachmentRules.formAttachment("attref:att_x", null))
        assertEquals("attref:att_x", AttachmentRules.finalValue("attref:att_x") { error("must not save") })
        assertEquals(null to "fish.png", AttachmentRules.formAttachment("fish.png", null))
    }

    @Test
    fun editKeepsOrClearsProjectMemberAttachmentAndRebuildsCompound() {
        val original = TransactionJsonMapper.fromJson(
            LegacyJson.parseToJsonElement(
                """{"id":5,"documentNumber":5,"title":"x","category":"پرداخت مرکب","amount":5,"type":"expense","account":"بانک ملت","destinationAccount":"اجاره","project":"P","familyMember":"M","attachment":"attref:att_a","isCompound":true,"feeAmount":9,"loanId":3,"compoundSources":[{"id":"src-1","account":"بانک ملت","amount":5}],"compoundDestinations":[{"id":"dst-1","account":"اجاره","amount":5}]}""",
            ).jsonObject, 0,
        )
        assertNull(TransactionEditRules.unsupportedKind(original, false))
        val prefill = TransactionEditRules.prefill(original, accounts, TransactionLegMapper.records(original.compoundSourcesJson), TransactionLegMapper.records(original.compoundDestinationsJson))
        assertTrue(prefill.compound)
        assertEquals(listOf("بانک ملت"), prefill.sources.map { it.account?.name })
        assertEquals("P", prefill.project)
        val keep = TransactionDraft(
            type = "expense", date = "1405/10/01", amount = 0, party = null, wallet = null, description = "", feeEnabled = false, feeAmount = 0,
            compound = true, sources = prefill.sources.map { it.copy(amount = 8) }, destinations = prefill.destinations.map { it.copy(amount = 8) },
        )
        val kept = TransactionEditRules.apply(original, keep, TIME, TODAY)
        assertEquals("P", kept.project)
        assertEquals("M", kept.familyMember)
        assertEquals("attref:att_a", kept.attachment)
        assertEquals(8L, kept.amount)
        assertEquals(9L, kept.feeAmount)
        assertTrue(kept.extraJson!!.contains("loanId"))
        assertTrue(kept.compoundSourcesJson!!.contains("\"amount\":8"))
        val cleared = TransactionEditRules.apply(original, keep.copy(project = "", familyMember = "", attachment = ""), TIME, TODAY)
        assertNull(cleared.project)
        assertNull(cleared.familyMember)
        assertNull(cleared.attachment)
        assertEquals("refundReceipt", TransactionEditRules.unsupportedKind(original.copy(isRefundReceipt = true, isReversal = true), true))
        assertNull(TransactionEditRules.unsupportedKind(original.copy(isCompound = null, isReversal = true), true))
        assertEquals("compound", TransactionEditRules.unsupportedKind(original.copy(type = "transfer"), false))
    }

    private companion object {
        const val NOW = 1766400000000L
        const val TODAY = "1405/10/02"
        const val TIME = "12:34:56"
    }
}
