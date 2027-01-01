package com.maymoney.app.transactions

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.model.TransactionTemplate
import com.maymoney.app.domain.usecase.transactions.AddTransactionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** قواعد فرم ثبت سند ساده در برابر `Vq` (`067-inline.js`): خطاهای `nt`، شمارهٔ سند `ie` و رکورد `Xs`. */
class AddTransactionRulesTest {
    private fun account(id: Int, group: String, name: String, parent: Int? = null) = Account(
        sourceKey = "hesabno:accounts_v5", position = id, id = LegacyId(id.toString(), true), group = group, code = null,
        name = name, picture = null, parentId = parent?.let { LegacyId(it.toString(), true) }, active = true, pinned = null,
        system = null, locked = null, initialBalance = null, nature = null, extraJson = null,
    )

    private val bank = account(1, "bank", "ملت")
    private val cash = account(2, "cash", "صندوق")
    private val food = account(10, "expense", "خوراک")
    private val transport = account(11, "expense", "حمل و نقل")
    private val taxi = account(12, "expense", "تاکسی", parent = 11)
    private val accounts = listOf(bank, cash, food, transport, taxi)

    private fun draft(type: String = "expense", amount: Long = 50_000, party: Account? = food, wallet: Account? = bank, fee: Boolean = false, feeAmount: Long = 0, description: String = "") =
        TransactionDraft(type, "1405/09/17", amount, party, wallet, description, fee, feeAmount)

    private fun messages(d: TransactionDraft) = AddTransactionRules.validate(d, accounts).map { it.message }

    @Test
    fun emptyFormListsEveryErrorInWebViewOrder() {
        assertEquals(
            listOf("مبلغ تراکنش مشخص نشده است.", "پرداخت به: انتخاب نشده است.", "از حساب: انتخاب نشده است."),
            messages(draft(amount = 0, party = null, wallet = null)),
        )
        assertEquals(listOf("دریافت از: انتخاب نشده است.", "به حساب: انتخاب نشده است."), messages(draft("income", party = null, wallet = null)))
        assertEquals(listOf("از حساب: انتخاب نشده است.", "به حساب: انتخاب نشده است."), messages(draft("transfer", party = null, wallet = null)))
        assertEquals(listOf("تاریخ سند مشخص نشده است."), AddTransactionRules.validate(draft().copy(date = ""), accounts).map { it.message })
    }

    @Test
    fun generalCategorySameAccountAndFee() {
        assertEquals(
            listOf("سرفصل «حمل و نقل» سرفصل کلی است؛ لطفاً یکی از زیرمجموعه‌های دقیق آن را انتخاب کنید."),
            messages(draft(party = transport)),
        )
        assertEquals(emptyList<String>(), messages(draft(party = taxi)))
        assertEquals(emptyList<String>(), messages(draft(party = food)))
        assertEquals(listOf("حساب مبدأ و مقصد نمی‌توانند یکسان باشند."), messages(draft("transfer", party = bank, wallet = bank)))
        assertEquals(listOf("مبلغ کارمزد مشخص نشده است."), messages(draft(fee = true)))
        // دریافت کارمزد ندارد (`de` فقط پرداخت/انتقال).
        assertEquals(emptyList<String>(), messages(draft("income", party = account(20, "income", "حقوق"), fee = true)))
    }

    @Test
    fun nextDocumentNumberIsTheSmallestFreePositiveNumber() {
        fun key(id: String, idNumber: Boolean, doc: String?, docNumber: Boolean = true) = TransactionListKey(
            0, LegacyId(id, idNumber), doc?.let { LegacyId(it, docNumber) }, null, null, "expense", 1, null, null, null, false, null, null,
        )
        assertEquals(1L, AddTransactionRules.nextDocumentNumber(emptyList()))
        // seed9: اسناد ۱ تا ۱۳ ⇒ «سند #۱۴» در WebView.
        assertEquals(14L, AddTransactionRules.nextDocumentNumber((1..13).map { key(it.toString(), true, it.toString()) }))
        // شکاف پر می‌شود؛ شناسهٔ زمانی (≥ ۱e6) و شمارهٔ متنی حساب نمی‌شوند.
        assertEquals(
            2L,
            AddTransactionRules.nextDocumentNumber(listOf(key("1", true, null), key("1796682320297", true, null), key("3", true, "3"), key("9", true, "2", docNumber = false))),
        )
    }

    @Test
    fun builtRecordMatchesTheWebViewObject() {
        val expense = AddTransactionRules.build(draft(fee = true, feeAmount = 5_000), id = 1796682320297, documentNumber = 14, time = "09:05:07", today = "1405/09/17")
        assertEquals(LegacyId("1796682320297", true), expense.id)
        assertEquals(LegacyId("14", true), expense.documentNumber)
        assertEquals("خوراک", expense.title)
        assertEquals("خوراک", expense.category)
        assertEquals("ملت", expense.account)
        assertNull(expense.destinationAccount)
        assertEquals("normal", expense.method)
        assertEquals(5_000L, expense.feeAmount)
        assertEquals("هزینه کارمزد و بهره", expense.feeAccount)
        assertEquals(false, expense.hasManualDescription)
        assertNull(expense.notes)
        assertEquals("09:05:07", expense.time)

        val transfer = AddTransactionRules.build(draft("transfer", party = bank, wallet = cash, fee = false, description = "  شارژ صندوق "), 2, 15, "10:00:00", "1405/09/17")
        assertEquals("شارژ صندوق", transfer.title)
        assertEquals("انتقال", transfer.category)
        assertEquals("ملت", transfer.account)
        assertEquals("صندوق", transfer.destinationAccount)
        assertEquals("شارژ صندوق", transfer.notes)
        assertEquals(true, transfer.hasManualDescription)
        assertNull(transfer.feeAmount)

        val untitledTransfer = AddTransactionRules.build(draft("transfer", party = bank, wallet = cash), 3, 16, "10:00:00", "1405/09/17")
        assertEquals("انتقال به صندوق", untitledTransfer.title)
        // تاریخ بدون «/» ⇒ امروز (`Rt()`).
        assertEquals("1405/09/17", AddTransactionRules.build(draft().copy(date = "14050917"), 4, 17, "10:00:00", "1405/09/17").date)
    }

    /** ۵ه-۲: پیش‌پر کردن فرم از میانبر (`initialShortcut` در `Vq` و `_0`). */
    @Test
    fun shortcutTemplateFillsBothRowsLikeTheWebView() {
        val mellat2 = account(3, "bank", "حساب جاری").copy(active = false)
        val items = listOf(bank, cash, food, transport, taxi, mellat2).map { PickerAccount(it, false, null, null, if (it === mellat2) "بانك ملي" else null) }
        val t = TransactionTemplate("expense", "45000", "خوراک", "ملت", "نان", "نان روزانه")
        assertEquals(food, AddTransactionRules.templateParty(t, items))
        assertEquals(bank, AddTransactionRules.templateWallet(t, items))
        // نام دقیق نیست ولی تنها بانک منطبق `_0` (ی/ک عربی، فاصله، «بانک») پیدا می‌شود؛ حساب غیرفعال هم.
        assertEquals(mellat2, AddTransactionRules.templateWallet(t.copy(from = "بانک ملی"), items))
        assertEquals(bank, AddTransactionRules.matchBank(" بانک  ملت", items))
        assertNull(AddTransactionRules.matchBank("شتاب", items))
        assertNull(AddTransactionRules.templateParty(t.copy(to = "ناموجود"), items))
        // بانک ناشناخته: حساب بانکی موقت ‎-999‎ با همان نام.
        val synthetic = AddTransactionRules.templateWallet(t.copy(from = "بانک آینده"), items)!!
        assertEquals(LegacyId("-999", true), synthetic.id)
        assertEquals("bank", synthetic.group)
        assertEquals("12099", synthetic.code)
        assertEquals("بانک آینده", synthetic.name)
        assertNull(AddTransactionRules.templateWallet(t.copy(from = null), items))
        assertNull(AddTransactionRules.templateWallet(t.copy(from = ""), items))
        // B229: میانبر بی حساب («  ») ⇒ ردیف دوم خالی حتی با حسابی بی‌نام؛ ردیف اول همان سرفصل.
        val unnamed = PickerAccount(account(9, "cash", ""), false, null, null, null)
        assertNull(AddTransactionRules.templateWallet(t.copy(from = "  "), items + unnamed))
        assertNull(AddTransactionRules.templateWallet(t.copy(from = ""), items + unnamed))
        assertEquals(food, AddTransactionRules.templateParty(t.copy(from = ""), items))
        // دو بانک هم‌نام پس از نرمال‌سازی: `_0` هیچ‌کدام را برنمی‌گرداند.
        val twin = PickerAccount(account(4, "bank", "ملت ۲"), false, null, null, "ملت")
        assertNull(AddTransactionRules.matchBank("بانک ملت", items + twin))
    }
}
