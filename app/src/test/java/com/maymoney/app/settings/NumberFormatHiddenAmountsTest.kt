package com.maymoney.app.settings

import androidx.paging.testing.asSnapshot
import com.maymoney.app.core.format.NumberFormatPreference
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.transaction
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionCardDetails
import com.maymoney.app.domain.model.TransactionCardLeg
import com.maymoney.app.domain.model.TransactionListDay
import com.maymoney.app.domain.model.TransactionListIcon
import com.maymoney.app.domain.model.TransactionListItem
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.cheques.ChequeWriteRules
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.GetTransactionListUseCase
import com.maymoney.app.domain.usecase.transactions.LinkedDocumentRules
import com.maymoney.app.ui.feature.addtransaction.AddTransactionFormatter
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadRules
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.reports.FamilyProjectViewModel
import com.maymoney.app.ui.feature.reports.FinancialSummaryViewModel
import com.maymoney.app.ui.feature.reports.TrialBalanceViewModel
import com.maymoney.app.ui.feature.transactions.TransactionListRowUi
import com.maymoney.app.ui.feature.transactions.TransactionsFormatter
import com.maymoney.app.ui.feature.transactions.TransactionsViewModel
import com.maymoney.app.ui.state.AmountsVisibility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * آزمون تفاضلی «جداسازی ارقام» روی همهٔ مبالغ و چشم «مخفی کردن مبالغ» فهرست تراکنش‌ها (فاز C، C-8b2) در برابر **کد واقعی 067/101**:
 * `tools/js/native-number-format-fixtures.cjs` `uk`/`F0` را با `__safeGet` درون‌حافظه برای همهٔ ترکیب‌های `hesabno:numFormat` و
 * `hesabno:number_format` اجرا می‌کند، `toLocaleString("fa-IR")` جاهای بی تنظیم را می‌نویسد و شاخه‌های پنهان `R9` را با `x = true`
 * اجرا می‌کند (`app/src/test/resources/settings/js-number-format-fixtures.json`).
 *
 * B122 جدا سنجیده می‌شود: WebView در جاهای `toLocaleString("fa-IR")` تنظیم کاربر را نادیده می‌گیرد؛ Native با قالب ذخیره‌شده همان
 * گروه‌بندی `F0` را می‌کشد و بی قالب ذخیره‌شده همان «٬» WebView.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NumberFormatHiddenAmountsTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/settings/js-number-format-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    private val values: List<Double> by lazy { fixture["values"]!!.jsonArray.map { it.jsonPrimitive.content.toDouble() } }

    private data class Row(val numFormat: String?, val numberFormat: String?, val separator: String, val amounts: List<String>)

    private val rows: List<Row> by lazy {
        fixture["formats"]!!.jsonArray.map { it.jsonObject }.map { o ->
            Row(
                o["numFormat"]!!.jsonPrimitive.contentOrNull,
                o["numberFormat"]!!.jsonPrimitive.contentOrNull,
                o["separator"]!!.jsonPrimitive.content,
                o["amounts"]!!.jsonArray.map { it.jsonPrimitive.content },
            )
        }
    }

    private class Stored(private val values: Map<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }

    private fun stored(numFormat: String?, numberFormat: String?) = Stored(
        buildMap {
            numFormat?.let { put("hesabno:numFormat", it) }
            numberFormat?.let { put("hesabno:number_format", it) }
        },
    )

    @Test
    fun everyKeyCombinationReadsAndFormatsLikeUkAndF0() {
        assertEquals(49, rows.size)
        for (r in rows) {
            // سند WebView (`uk`): `numFormat || number_format`. B154: Native دیگر قالب ذخیره‌شده را نمی‌خواند و همیشه «standard» است.
            val raw = NumberFormatPreference.resolve(r.numFormat, r.numberFormat)
            assertEquals("B154 ${r.numFormat}/${r.numberFormat}", NumberFormatPreference.STANDARD, runBlocking { HomeSettings.numberFormat(stored(r.numFormat, r.numberFormat)) })
            assertEquals("uk ${r.numFormat}/${r.numberFormat}", r.separator, NumberFormatPreference.separator(raw))
            values.forEachIndexed { i, v -> assertEquals("F0($v) ${r.numFormat}/${r.numberFormat}", r.amounts[i], Numbers.formatAmount(v, raw)) }
        }
        // `uk` با `||`: رشتهٔ خالی numFormat به کلید قدیمی می‌رسد (پیش از C-8b2 فقط null می‌رسید) — سند WebView؛ Native B154 «standard».
        assertEquals("slash", NumberFormatPreference.resolve("", "slash"))
        assertEquals(NumberFormatPreference.STANDARD, runBlocking { HomeSettings.numberFormat(stored("", "slash")) })
        assertEquals(",", NumberFormatPreference.separator(runBlocking { HomeSettings.numberFormat(stored(null, null)) }))
    }

    private val faLocale: List<Pair<Long, String>> by lazy {
        fixture["faLocale"]!!.jsonArray.map { it.jsonObject }.map { it["value"]!!.jsonPrimitive.long to it["text"]!!.jsonPrimitive.content }
    }

    @Test
    fun withoutAStoredFormatTheFaLocaleSpotsStayExactlyLikeWebView() {
        for ((value, text) in faLocale) {
            assertEquals(text, FamilyProjectViewModel.digits(value))
            assertEquals(text, TrialBalanceViewModel.num(value))
            if (value >= 0) {
                assertEquals(text, FinancialSummaryViewModel.axisNumber(value))
                assertEquals(text, AddTransactionFormatter.faLocale(value))
                assertEquals(text, LinkedDocumentRules.faLocale(value))
                assertEquals(text, ChequeWriteRules.faGroup(value))
                assertEquals(text, AmountKeypadRules.display(value.toString()))
                assertEquals(text, Numbers.toPersianDigits(NumberFormatPreference.group(value.toString(), NumberFormatPreference.localeSeparator(null))))
            }
        }
        val rendered = fixture["hidden"]!!.jsonObject["day101Rendered"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(rendered, listOf(71_745_000L, -3_000_000L, 0L).map { TransactionsFormatter.dayBalance(it, HomeSettings()) })
    }

    @Test
    fun b122AStoredFormatReachesEveryFaLocaleAmount() {
        val i = values.indexOf(1_205_000.0)
        for (r in rows.filter { NumberFormatPreference.resolve(it.numFormat, it.numberFormat) != null }) {
            val raw = NumberFormatPreference.resolve(r.numFormat, r.numberFormat)
            val sep = NumberFormatPreference.localeSeparator(raw)
            val expected = r.amounts[i] // F0(1205000) با همان قالب
            val webView = faLocale.first { it.first == 1_205_000L }.second
            assertEquals(expected, FamilyProjectViewModel.digits(1_205_000, sep))
            assertEquals(expected, TrialBalanceViewModel.num(1_205_000, sep))
            assertEquals(expected, FinancialSummaryViewModel.axisNumber(1_205_000, sep))
            assertEquals(expected, AddTransactionFormatter.faLocale(1_205_000, raw))
            assertEquals(expected, LinkedDocumentRules.faLocale(1_205_000, sep))
            assertEquals(expected, ChequeWriteRules.faGroup(1_205_000, sep))
            assertEquals(expected, AmountKeypadRules.display("1205000", raw))
            assertEquals("$expected ریال", TransactionsFormatter.dayBalance(1_205_000, HomeSettings(numberFormatRaw = raw)))
            // WebView (B122): همان جا همیشه «۱٬۲۰۵٬۰۰۰» است، حتی وقتی کاربر قالب دیگری ذخیره کرده.
            if (r.separator != "٬") assertNotEquals(webView, expected)
        }
    }

    private fun branches(label: String) = fixture["hidden"]!!.jsonObject["branches"]!!.jsonArray.map { it.jsonObject }
        .filter { it["label"]!!.jsonPrimitive.content == label }.map { it["text"]!!.jsonPrimitive.content }

    private val card = TransactionCardDetails(
        position = 6, documentKey = LegacyId("7", true), title = "قبض برق", amountWithFee = 1_210_000, date = "1405/09/17", type = "expense",
        account = "ملی", destinationAccount = null, category = "قبوض", method = "cash", feeAmount = 5_000, project = null, familyMember = null,
        description = null, isCompound = true, legsFrom = listOf(TransactionCardLeg("ملی", 1_000_000)), legsTo = listOf(TransactionCardLeg("قبوض", 205_000)),
        attachment = null, isReversal = false, reversalOf = null, reversalParentPosition = null, reversalParentHasCheck = false, refundReceipt = false,
        correctedBy = null, correctedPosition = null, correctedIsRefund = false, check = null, locked = false, dependent = false, cancelLabel = "",
        refundable = false,
    )

    @Test
    fun hiddenBranchesMatchR9() {
        val hidden = fixture["hidden"]!!.jsonObject
        assertEquals(listOf("i9", "M9", "R9"), hidden["rootSharesWith"]!!.jsonArray.map { it.jsonPrimitive.content })
        assertTrue(hidden["rootState"]!!.jsonPrimitive.boolean && hidden["toggle"]!!.jsonPrimitive.boolean)
        assertTrue(hidden["dayTotal101SkipsHidden"]!!.jsonPrimitive.boolean)
        val settings = HomeSettings(numberFormatRaw = "slash")
        assertEquals("+" + branches("dayPositive").single(), TransactionsFormatter.dayBalance(5, settings, hidden = true))
        assertEquals("−" + branches("dayNegative").single(), TransactionsFormatter.dayBalance(-5, settings, hidden = true))
        assertEquals(branches("dayZero").single(), TransactionsFormatter.dayBalance(0, settings, hidden = true))
        val item = TransactionListItem(6, "قبض برق", RecentKind.Expense, 1_205_000, true, false, null, null, null, false, TransactionListIcon.Emoji("🍔"))
        assertEquals("− " + branches("itemAmount").single(), TransactionsFormatter.item(item, settings, hidden = true).amountText)
        assertEquals("− ۱/۲۰۵/۰۰۰ ریال", TransactionsFormatter.item(item, settings).amountText)
        val ui = TransactionsFormatter.card(card, settings, hidden = true)
        assertEquals(branches("fee").single(), ui.feeText)
        assertEquals(branches("leg"), listOf(ui.legsFrom.single().amountText, ui.legsTo.single().amountText))
        assertEquals("۵/۰۰۰ ریال", TransactionsFormatter.card(card, settings).feeText)
        assertEquals(branches("deleteAmount").single(), TransactionsFormatter.HIDDEN_AMOUNT)
    }

    // ---- ViewModel: یک وضعیت چشم مشترک (فقط حافظه) ----

    private fun doc(position: Int, type: String, title: String, amount: Long, date: String): Transaction =
        transaction(type, null, null, amount = amount, position = position).copy(
            id = LegacyId((position + 1).toString(), true), documentNumber = LegacyId((position + 1).toString(), true), title = title, date = date,
        )

    private val docs = listOf(doc(0, "income", "حقوق", 50_000_000, "1405/09/14"), doc(1, "expense", "نان", 1_250_000, "1405/09/16"))

    private class FakeList(private val docs: List<Transaction>) : TransactionListRepository {
        override suspend fun getListKeys() = docs.map {
            TransactionListKey(it.position, it.id, it.documentNumber, it.date, it.time, it.type, it.amount, it.feeAmount, it.method, it.isReversal, false, null, null)
        }
        override suspend fun searchPositions(raw: String, ascii: String, num: String) = docs.map { it.position }.toSet()
    }

    private class FakeTransactions(private val items: List<Transaction>) : TransactionRepository {
        override suspend fun getAll(): List<Transaction> = error("not used")
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBetweenDates(fromDate: String, toDate: String) = error("not used")
        override suspend fun getWithEmbeddedCheck() = error("not used")
        override suspend fun findFirstNonReversalByDocumentKey(key: String) = error("not used")
        override suspend fun getSortKeys(): List<TransactionSortKey> = error("not used")
        override suspend fun getByPositions(positions: List<Int>) = items.filter { it.position in positions }
    }

    private class NoAccounts : AccountRepository {
        override suspend fun getAll() = emptyList<Account>()
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = 0
        override suspend fun getBySource(sourceKey: String) = emptyList<Account>()
    }

    private val noLogos = object : BankLogoRepository {
        override suspend fun logo(shortName: String): ByteArray? = null
    }

    private fun amounts(rows: List<TransactionListRowUi>) = rows.map {
        when (it) {
            is TransactionListRowUi.Day -> it.balanceText
            is TransactionListRowUi.Item -> it.amountText
        }
    }

    @Test
    fun theHomeEyeHidesTheTransactionsListAndNothingIsSaved() = runTest {
        val store = Stored(mapOf("hesabno:numFormat" to "", "hesabno:number_format" to "space"))
        val visibility = AmountsVisibility()
        val vm = TransactionsViewModel(
            GetTransactionListUseCase(FakeList(docs), FakeTransactions(docs), LedgerAccountsSource(NoAccounts()), noLogos),
            store, { JalaliDate(1405, 9, 16) }, visibility = visibility,
        )
        // WebView: کلید خالی numFormat ⇒ number_format «space» (`uk`). B154 (تفاوت عمدی): Native همیشه «,»؛ گردش روز 101 بی «+».
        assertEquals(listOf("−۱,۲۵۰,۰۰۰ ریال", "− ۱,۲۵۰,۰۰۰ ریال", "۵۰,۰۰۰,۰۰۰ ریال", "+ ۵۰,۰۰۰,۰۰۰ ریال"), amounts(vm.rows.asSnapshot()))
        visibility.toggle() // دکمهٔ چشم خانه
        assertEquals(listOf("−•••", "− ••••", "+•••", "+ ••••"), amounts(vm.rows.asSnapshot()))
        visibility.toggle()
        assertFalse(amounts(vm.rows.asSnapshot()).any { it.contains('•') })
        assertEquals(0, store.writes)
    }
}
