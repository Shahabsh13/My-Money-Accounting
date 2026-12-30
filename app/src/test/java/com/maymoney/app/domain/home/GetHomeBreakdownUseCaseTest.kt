package com.maymoney.app.domain.home

import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.check
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.transaction
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.HomeBreakdownChip
import com.maymoney.app.domain.model.LedgerBalanceAggregates
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LedgerLeg
import com.maymoney.app.domain.model.LedgerSplitAggregates
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.home.GetHomeBreakdownUseCase
import com.maymoney.app.domain.usecase.home.HomeBreakdownRules
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 4b: پنجرهٔ «هزینه‌ها و درآمدها» (`D9` + 152) روی دادهٔ مرجع WebView `tools/reference-capture/seeds/home-taps.cjs`
 * (امروز ۱۴۰۵/۰۹/۱۶؛ مرجع‌های `docs/references/phaseC/home-breakdown-{expense,income}-*`): ترتیب، مبالغ `Cs`، جمع‌ها
 * (هزینهٔ ماه ۹٬۹۴۲٬۰۰۰ با کارمزد ۱۲٬۰۰۰، درآمد ۲۸٬۰۰۰٬۰۰۰، خالص ۱۸٬۰۵۸٬۰۰۰)، حساب‌های سند مرکب، برچسب چک، شکلک سرفصل و لوگوی «بانک ملی».
 */
class GetHomeBreakdownUseCaseTest {
    private class FakeTransactions(private val items: List<Transaction>) : TransactionRepository {
        override suspend fun getAll(): List<Transaction> = error("full load")
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBetweenDates(fromDate: String, toDate: String) =
            items.filter { (it.date ?: "") >= fromDate && (it.date ?: "") <= toDate }
        override suspend fun getWithEmbeddedCheck() = items.filter { it.check != null }
        override suspend fun getSortKeys() = items.map { com.maymoney.app.domain.model.TransactionSortKey(it.position, it.id, it.documentNumber, it.date, it.time) }
        override suspend fun getByPositions(positions: List<Int>) = items.filter { it.position in positions }
        override suspend fun findFirstNonReversalByDocumentKey(key: String) = null
    }

    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    private class FakeLedger : LedgerRepository {
        override suspend fun balanceAggregates(): LedgerBalanceAggregates = error("not used")
        override suspend fun splitAggregates(fromDate: String?, toDate: String?): LedgerSplitAggregates = error("not used")
        override suspend fun referencedNames(): List<String> = error("not used")
        override suspend fun documentsReferencing(
            rawNames: Collection<String>,
            includeCheckDocuments: Boolean,
            includePositiveFeeDocuments: Boolean,
        ): List<LedgerDocument> = error("not used")
        override suspend fun refundSourceCategory(documentNumber: String): String? = null
    }

    private fun account(id: Int, group: String, name: String, picture: String? = null) = Account(
        sourceKey = "hesabno:accounts_v5", position = id, id = LegacyId(id.toString(), true), group = group, code = null,
        name = name, picture = picture, parentId = null, active = true, pinned = null, system = null, locked = null,
        initialBalance = null, nature = null, extraJson = null,
    )

    private val accounts = listOf(
        account(1, "bank", "ملت"), account(2, "bank", "بانک ملی"), account(3, "cash", "صندوق"),
        account(10, "expense", "خوراک", "🍔"), account(11, "income", "حقوق", "💰"), account(12, "expense", "حمل و نقل"),
        account(13, "expense", "هزینه کارمزد و بهره"), account(20, "person", "علی"),
        account(22, "asset", "اسناد دریافتنی", "📄"), account(23, "liability", "اسناد پرداختنی", "🧾"),
    )

    private fun doc(pos: Int, number: Int, type: String, title: String, amount: Long, account: String?, category: String?, date: String, time: String? = null) =
        transaction(type, null, null, amount = amount, position = pos).copy(
            documentNumber = LegacyId(number.toString(), true), title = title, account = account, category = category, date = date, time = time,
        )

    private val seed = listOf(
        doc(0, 1, "income", "حقوق آذر", 25_000_000, "ملت", "حقوق", "1405/09/01"),
        doc(1, 2, "expense", "خرید ماهانه", 3_200_000, "ملت", "خوراک", "1405/09/05").copy(feeAmount = 12_000),
        doc(2, 3, "transfer", "برداشت نقدی", 2_000_000, "ملت", null, "1405/09/08").copy(destinationAccount = "صندوق"),
        doc(3, 4, "expense", "چک اجاره", 4_000_000, "ملت", "خوراک", "1405/09/10")
            .copy(method = "check", check = check("cleared", "1405/09/12").copy(number = "7720", bank = "ملت", linkedBank = "ملت")),
        doc(4, 5, "expense", "چک در جریان", 900_000, "اسناد پرداختنی", "خوراک", "1405/09/11")
            .copy(method = "check", check = check("issued", "1405/10/12").copy(number = "7721", bank = "ملت")),
        doc(5, 6, "expense", "سند مرکب خرید", 1_500_000, null, null, "1405/09/14").copy(
            isCompound = true,
            compoundSourcesJson = """[{"account":"ملت","amount":1000000},{"account":"صندوق","amount":500000}]""",
            compoundDestinationsJson = """[{"account":"خوراک","amount":1000000},{"account":"حمل و نقل","amount":500000}]""",
        ),
        doc(6, 7, "expense", "ناهار", 250_000, "صندوق", "خوراک", "1405/09/16", "13:10"),
        doc(7, 8, "expense", "تاکسی", 80_000, "ملت", "حمل و نقل", "1405/09/16", "09:20"),
        doc(8, 9, "income", "پاداش", 3_000_000, "بانک ملی", "حقوق", "1405/09/16", "08:00"),
        // ماه پیش: بیرون از پنجره.
        doc(9, 10, "expense", "آبان", 1, "ملت", "خوراک", "1405/08/30"),
    )

    private val meliLogo = byteArrayOf(1, 2, 3)

    private fun useCase() = GetHomeBreakdownUseCase(
        FakeTransactions(seed), LedgerAccountsSource(FakeAccounts(accounts)), FakeLedger(), LedgerDocumentMapper::fromTransaction,
    ) { short -> if (short == "ملی") meliLogo else null }

    @Test
    fun webViewReferenceScenario() = runBlocking {
        val all = useCase()("1405/09/16")
        val expenses = all.filter { it.expenseAmount > 0 }
        val incomes = all.filter { it.incomeAmount > 0 }
        // مرجع «هزینه‌ها»: ناهار، تاکسی، سند مرکب، چک در جریان، چک اجاره، خرید ماهانه.
        assertEquals(listOf(6, 7, 5, 4, 3, 1), expenses.map { it.position })
        assertEquals(listOf(250_000L, 80_000L, 1_500_000L, 900_000L, 4_000_000L, 3_212_000L), expenses.map { it.expenseAmount })
        assertEquals(9_942_000L, expenses.sumOf { it.expenseAmount })
        assertEquals(listOf(8, 0), incomes.map { it.position })
        assertEquals(28_000_000L, incomes.sumOf { it.incomeAmount })
        assertEquals(listOf(true, true), expenses.take(2).map { it.isToday })
        assertEquals(listOf(true, false), incomes.map { it.isToday })
        // انتقال بی درآمد/هزینه در هیچ زبانه نیست.
        assertEquals(null, all.firstOrNull { it.position == 2 })

        val compound = expenses[2]
        assertEquals("سند مرکب", HomeBreakdownRules.title(compound, true))
        assertEquals("ملت، صندوق", HomeBreakdownRules.accountText(compound, true))
        assertEquals(listOf(HomeBreakdownChip("compound", "سند مرکب")), compound.chips)
        assertEquals(listOf(HomeBreakdownChip("check", "چک: ۷۷۲۱")), expenses[3].chips)
        assertEquals("اسناد پرداختنی", HomeBreakdownRules.accountText(expenses[3], true))
        assertEquals(listOf(HomeBreakdownChip("check", "چک: ۷۷۲۰")), expenses[4].chips)
        assertEquals("🍔", expenses[0].expensePicture)
        assertNull(expenses[1].expensePicture)
        assertEquals("💰", incomes[0].incomePicture)
        assertArrayEquals(meliLogo, incomes[0].accountLogo)
        assertNull(expenses[1].accountLogo)
        assertEquals("۱۴۰۵/۰۹/۱۶", HomeBreakdownRules.dateLabel(expenses[0].date))
        assertEquals("ناهار", HomeBreakdownRules.title(expenses[0], true))
    }

    @Test
    fun presentationRulesOfScript152() {
        assertEquals("۱۴۰۵/۰۹/۰۵", HomeBreakdownRules.dateLabel("امروز، 1405-9-5"))
        assertEquals("۱۴۰۵/۰۹/۰۷", HomeBreakdownRules.dateLabel("۷ آذر ۱۴۰۵"))
        assertEquals("", HomeBreakdownRules.dateLabel("بی تاریخ"))
        assertEquals("یادداشت", HomeBreakdownRules.manualDescription(true, "یادداشت", "شرح"))
        assertEquals("شرح", HomeBreakdownRules.manualDescription(null, "یادداشت", " شرح "))
        assertEquals("", HomeBreakdownRules.manualDescription(false, "یادداشت", "شرح"))
        // مبلغ صفر کنار گذاشته، نام تکراری (با فاصله/حروف) یک بار، مبلغ نامعتبر نگه داشته.
        assertEquals(listOf("ملت", "صندوق"), HomeBreakdownRules.compoundAccounts(listOf(LedgerLeg("ملت", 5), LedgerLeg(" ملت ", 1), LedgerLeg("بلو", 0), LedgerLeg("صندوق", null)), "x"))
        assertEquals(listOf("پشتیبان"), HomeBreakdownRules.compoundAccounts(emptyList(), " پشتیبان "))
        assertEquals(
            listOf("compound", "project", "reversal", "family", "check", "reversed"),
            HomeBreakdownRules.chips(true, "خانه", true, LegacyId("12", true), "مریم", check(null), LegacyId("20", true)).map { it.kind },
        )
        assertEquals("اصلاحیه · عطف به #۱۲", HomeBreakdownRules.chips(false, null, true, LegacyId("12", true), null, null, null).single().text)
        assertEquals("چک", HomeBreakdownRules.chips(false, null, false, null, null, check(null), null).single().text)
        assertEquals("ملی", HomeBreakdownRules.bankShortName("بانک  ملی"))
        assertNull(HomeBreakdownRules.bankShortName("ملی"))
        // عنوانی که همان توضیح دستی است ⇒ نام سرفصل؛ عنوان خالی ⇒ سرفصل یا «هزینه عمومی»/«درآمد عمومی».
        val base = runBlocking { useCase()("1405/09/16") }.first { it.position == 6 }
        assertEquals("خوراک", HomeBreakdownRules.title(base.copy(title = "ناهار", manualDescription = "ناهار"), true))
        assertEquals("هزینه عمومی", HomeBreakdownRules.title(base.copy(title = "", category = null), true))
        assertEquals("درآمد عمومی", HomeBreakdownRules.title(base.copy(title = "", category = ""), false))
        assertEquals("حساب پیش‌فرض", HomeBreakdownRules.accountText(base.copy(account = null), true))
    }
}
