package com.maymoney.app.transactions

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.EmbeddedCheck
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.usecase.transactions.TransactionEditRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** پیش‌پر و رکورد ذخیرهٔ فرم ویرایش (`Vq` + `Xs` + `Y` در `067-inline.js`) و اصلاح فقط Native B39. */
class TransactionEditRulesTest {
    private fun account(id: Int, group: String, name: String) = Account(
        sourceKey = "hesabno:accounts_v5", position = id, id = LegacyId(id.toString(), true), group = group, code = "1$id", name = name,
        picture = null, parentId = null, active = true, pinned = null, system = null, locked = null, initialBalance = null, nature = null,
        extraJson = null,
    )

    private val accounts = listOf(account(1, "bank", "ملت"), account(2, "cash", "صندوق"), account(3, "expense", "خوراک"), account(4, "income", "حقوق"))

    private fun doc(
        type: String = "expense", title: String? = "نان", category: String? = "خوراک", account: String? = "ملت",
        destination: String? = null, notes: String? = null, manual: Boolean? = null, fee: Long? = null, extra: String? = null,
        documentNumber: LegacyId? = LegacyId("14", true), time: String? = "08:00:00", date: String? = "1405/9/7",
    ) = Transaction(
        position = 3, id = LegacyId("1796682320297", true), documentNumber = documentNumber, title = title, category = category,
        amount = 250_000, date = date, time = time, type = type, method = null, account = account, destinationAccount = destination,
        project = "بازسازی", familyMember = "", notes = notes, description = "از پیامک", hasManualDescription = manual, attachment = "attref:1",
        isCompound = null, compoundSourcesJson = null, compoundDestinationsJson = null, isReversal = null, reversalOfDocNumber = null,
        reversedByDocNumber = null, feeAmount = fee, feeAccount = fee?.let { "هزینه کارمزد و بهره" }, isRefundReceipt = null,
        refundCategoryGroup = "expense", check = null, extraJson = extra,
    )

    @Test
    fun descriptionFollowsTheFormEffect() {
        assertEquals("", TransactionEditRules.description(doc(notes = "دستی", manual = false)))
        assertEquals("دستی", TransactionEditRules.description(doc(notes = "  دستی ", manual = true)))
        assertEquals("نان", TransactionEditRules.description(doc(notes = null, manual = true)))
        // بی `hasManualDescription`: یادداشت فقط وقتی شرح است که برابر دسته و ساختهٔ فرم نباشد.
        assertEquals("قدیمی", TransactionEditRules.description(doc(notes = "قدیمی")))
        assertEquals("", TransactionEditRules.description(doc(notes = "خوراک")))
        assertEquals("", TransactionEditRules.description(doc(notes = "پرداخت به خوراک")))
        assertEquals("", TransactionEditRules.description(doc(notes = "دریافت چک از علی")))
        assertEquals("", TransactionEditRules.description(doc(notes = "انتقال به صندوق")))
        assertEquals("", TransactionEditRules.description(doc(notes = "برگشت وجه از سند ۳")))
        assertEquals("پرداخت‌ها", TransactionEditRules.description(doc(notes = "پرداخت‌ها")))
    }

    @Test
    fun prefillFindsAccountsByNameForEachType() {
        val expense = TransactionEditRules.prefill(doc(fee = 5_000), accounts)
        assertEquals("خوراک", expense.party?.name)
        assertEquals("ملت", expense.wallet?.name)
        assertTrue(expense.feeEnabled)
        assertEquals(5_000L, expense.feeAmount)
        assertEquals("14", expense.documentKey?.text)
        assertEquals("1405/9/7", expense.date)
        val transfer = TransactionEditRules.prefill(doc(type = "transfer", category = "انتقال", account = "ملت", destination = "صندوق"), accounts)
        assertEquals("ملت", transfer.party?.name)
        assertEquals("صندوق", transfer.wallet?.name)
        assertFalse(transfer.feeEnabled)
        // سرفصل حذف‌شده: ردیف خالی می‌ماند و اعتبارسنجی «… انتخاب نشده است.» می‌دهد.
        assertNull(TransactionEditRules.prefill(doc(category = "ناموجود"), accounts).party)
        // بی شمارهٔ سند: `f.documentNumber || f.id`.
        assertEquals("1796682320297", TransactionEditRules.prefill(doc(documentNumber = null), accounts).documentKey?.text)
        assertEquals("1796682320297", TransactionEditRules.prefill(doc(documentNumber = LegacyId("0", true)), accounts).documentKey?.text)
    }

    @Test
    fun unsupportedKinds() {
        assertNull(TransactionEditRules.unsupportedKind(doc(), dependent = false))
        assertEquals("dependent", TransactionEditRules.unsupportedKind(doc(), dependent = true))
        // C-2: سند اصلاحی و سند مرکب (غیرانتقال) ویرایش‌پذیر شدند؛ رسید برگشت وجه پنجرهٔ 132 و مرکبِ انتقال هنوز نه.
        assertNull(TransactionEditRules.unsupportedKind(doc().copy(isReversal = true), dependent = true))
        assertNull(TransactionEditRules.unsupportedKind(doc().copy(isCompound = true), dependent = false))
        assertEquals("refundReceipt", TransactionEditRules.unsupportedKind(doc().copy(isReversal = true, isRefundReceipt = true), dependent = true))
        assertEquals("compound", TransactionEditRules.unsupportedKind(doc(type = "transfer").copy(isCompound = true), dependent = false))
        assertEquals("check", TransactionEditRules.unsupportedKind(doc().copy(method = "check"), dependent = false))
        val check = EmbeddedCheck("1", null, "1405/10/01", null, null, "in_progress", null, null)
        assertEquals("check", TransactionEditRules.unsupportedKind(doc().copy(check = check), dependent = false))
        assertEquals("type", TransactionEditRules.unsupportedKind(doc(type = "loan"), dependent = false))
    }

    @Test
    fun applyRebuildsFormFieldsAndKeepsEverythingElse() {
        val extra = "{\"loanId\":7,\"installmentId\":3,\"smsId\":\"x\"}"
        val original = doc(extra = extra, documentNumber = null).copy(reversedByDocNumber = LegacyId("20", true))
        val draft = TransactionDraft("expense", "1405/9/7", 300_000, accounts[2], accounts[0], " شیر ", true, 2_000)
        val updated = TransactionEditRules.apply(original, draft, "10:00:00", "1405/09/17")
        assertEquals("شیر", updated.title)
        assertEquals("خوراک", updated.category)
        assertEquals(300_000L, updated.amount)
        assertEquals("1405/9/7", updated.date)
        assertEquals("08:00:00", updated.time)
        assertEquals("normal", updated.method)
        assertEquals("ملت", updated.account)
        assertNull(updated.destinationAccount)
        assertEquals("شیر", updated.notes)
        assertEquals(true, updated.hasManualDescription)
        assertEquals(2_000L, updated.feeAmount)
        assertEquals("هزینه کارمزد و بهره", updated.feeAccount)
        // `documentNumber: Ct` = `f.documentNumber || f.id`.
        assertEquals(LegacyId("1796682320297", true), updated.documentNumber)
        // پروژه می‌ماند؛ عضو خانوادهٔ خالی مثل `Ee || void 0` حذف می‌شود.
        assertEquals("بازسازی", updated.project)
        assertNull(updated.familyMember)
        assertEquals("attref:1", updated.attachment)
        // B39: کلیدهایی که فرم نمی‌شناسد می‌مانند (WebView همه را دور می‌ریزد).
        assertEquals(extra, updated.extraJson)
        assertEquals("از پیامک", updated.description)
        assertEquals("expense", updated.refundCategoryGroup)
        assertEquals(LegacyId("20", true), updated.reversedByDocNumber)
        assertEquals(original.id, updated.id)
        assertEquals(original.position, updated.position)
    }

    @Test
    fun applyTimeAndFeeEdges() {
        val noTime = TransactionEditRules.apply(doc(time = null), TransactionDraft("expense", null, 1, accounts[2], accounts[0], "", false, 0), "10:00:00", "1405/09/17")
        assertEquals("10:00:00", noTime.time)
        // تاریخ نامعتبر ⇒ امروز (`ee.includes("/") ? ee : Rt()`).
        assertEquals("1405/09/17", noTime.date)
        // کارمزد خاموش در پرداخت حذف می‌شود.
        assertNull(noTime.feeAmount)
        // B39: سند دریافت کارمزد را نشان نمی‌دهد؛ کارمزد قبلی‌اش می‌ماند.
        val income = TransactionEditRules.apply(
            doc(type = "income", category = "حقوق", fee = 1_000), TransactionDraft("income", "1405/09/01", 1, accounts[3], accounts[0], "", false, 0),
            "10:00:00", "1405/09/17",
        )
        assertEquals(1_000L, income.feeAmount)
        assertEquals("هزینه کارمزد و بهره", income.feeAccount)
        // انتقال: عنوان «انتقال به {مقصد}»، دسته «انتقال».
        val transfer = TransactionEditRules.apply(
            doc(type = "transfer"), TransactionDraft("transfer", "1405/09/01", 5, accounts[0], accounts[1], "", false, 0), "10:00:00", "1405/09/17",
        )
        assertEquals("انتقال به صندوق", transfer.title)
        assertEquals("انتقال", transfer.category)
        assertEquals("ملت", transfer.account)
        assertEquals("صندوق", transfer.destinationAccount)
    }
}
