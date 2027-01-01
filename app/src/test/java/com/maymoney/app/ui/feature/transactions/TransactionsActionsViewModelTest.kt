package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.data.mapper.LinkedCancelApplier
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.transaction
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LinkedCancelPlan
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionEditRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.EditTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.GetTransactionCardUseCase
import com.maymoney.app.domain.usecase.transactions.GetTransactionListUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * کنش‌های کارت فهرست تراکنش‌ها در [TransactionsViewModel] (فاز C، C-1b): باز/بسته شدن کارت، پنجرهٔ «حذف سند شماره #N»، حذف با
 * پیام «برگرداندن» و بازگرداندن در همان ترتیب، قفل 201 و لغو اصلاحیه با پاک شدن `reversedByDocNumber` سند اصلی. هیچ نوشتنی در
 * `stored_values` نیست.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsActionsViewModelTest {
    private fun doc(position: Int, type: String, title: String, amount: Long, date: String): Transaction =
        transaction(type, null, null, amount = amount, position = position).copy(
            id = LegacyId((position + 1).toString(), true), documentNumber = LegacyId((position + 1).toString(), true),
            title = title, date = date, account = "ملت", category = "خوراک",
        )

    // سند ۲ (نان) با اصلاحیهٔ ۴ اصلاح شده است؛ سند ۳ (ناهار) آزاد است.
    private val initial = listOf(
        doc(0, "income", "حقوق", 50_000_000, "1405/09/14"),
        doc(1, "expense", "نان", 50_000, "1405/09/16").copy(reversedByDocNumber = LegacyId("4", true)),
        doc(2, "expense", "ناهار", 350_000, "1405/09/15"),
        doc(3, "income", "برگشت نان", 50_000, "1405/09/16").copy(isReversal = true, reversalOfDocNumber = LegacyId("2", true)),
    )

    /** پایگاه دادهٔ درون‌حافظه با همان قرارداد [TransactionEditRepository]. */
    private class Repo(var docs: List<Transaction>) : TransactionEditRepository {
        private fun reindex(list: List<Transaction>) = list.mapIndexed { i, t -> t.copy(position = i) }
        override suspend fun getAt(position: Int) = docs.firstOrNull { it.position == position }
        override suspend fun getReferenceCandidates() = docs.filter { it.reversalOfDocNumber != null || it.reversedByDocNumber != null || it.extraJson != null }
        override suspend fun getByDocumentKeys(keys: List<String>) = docs.filter { it.documentNumber?.text in keys || it.id?.text in keys }
        override suspend fun replaceAt(position: Int, transaction: Transaction) = transaction.also { t -> docs = docs.map { if (it.position == position) t else it } }
        override suspend fun deleteAt(position: Int, updated: List<Transaction>) {
            val byPosition = updated.associateBy { it.position }
            docs = reindex(docs.map { byPosition[it.position] ?: it }.filter { it.position != position })
        }
        override suspend fun getWithLegsAt(position: Int) = getAt(position)
        override suspend fun restoreDeleted(deleted: Transaction, previous: List<Transaction>) {
            val list = docs.toMutableList()
            list.add(deleted.position, deleted)
            val byPosition = previous.associateBy { it.position }
            docs = reindex(list).map { byPosition[it.position] ?: it }
        }
        override suspend fun cancelLinked(plan: LinkedCancelPlan) {
            val changes = plan.parents.associateBy { it.position }
            docs = reindex(docs.map { t -> changes[t.position]?.let { LinkedCancelApplier.apply(t, it) } ?: t }.filter { it.position != plan.childPosition })
        }
    }

    private class FakeList(private val repo: Repo) : TransactionListRepository {
        override suspend fun getListKeys() = repo.docs.map {
            TransactionListKey(it.position, it.id, it.documentNumber, it.date, it.time, it.type, it.amount, it.feeAmount, it.method, it.isReversal, false, null, null)
        }
        override suspend fun searchPositions(raw: String, ascii: String, num: String) = emptySet<Int>()
    }

    private class FakeTransactions(private val repo: Repo) : TransactionRepository {
        override suspend fun getAll(): List<Transaction> = error("the list must never load every document")
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = repo.docs.size
        override suspend fun getBetweenDates(fromDate: String, toDate: String) = error("not used")
        override suspend fun getWithEmbeddedCheck() = error("not used")
        override suspend fun findFirstNonReversalByDocumentKey(key: String) = error("not used")
        override suspend fun getSortKeys(): List<TransactionSortKey> = error("not used")
        override suspend fun getByPositions(positions: List<Int>) = repo.docs.filter { it.position in positions }
    }

    private class NoAccounts : AccountRepository {
        override suspend fun getAll() = emptyList<Account>()
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = 0
        override suspend fun getBySource(sourceKey: String) = emptyList<Account>()
    }

    private class Stored : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String): StoredValue? = null
        override suspend fun getAll() = emptyList<StoredValue>()
        override suspend fun save(value: StoredValue) { writes++ }
    }

    private val noLogos = object : BankLogoRepository {
        override suspend fun logo(shortName: String): ByteArray? = null
    }

    private val stored = Stored()

    private fun viewModel(repo: Repo): TransactionsViewModel {
        val accounts = LedgerAccountsSource(NoAccounts())
        return TransactionsViewModel(
            GetTransactionListUseCase(FakeList(repo), FakeTransactions(repo), accounts, noLogos),
            stored,
            { JalaliDate(1405, 9, 16) },
            getCard = GetTransactionCardUseCase(repo, TransactionExtraFields::references, { emptyList() }),
            editTransaction = EditTransactionUseCase(repo, accounts, TransactionExtraFields::references) { "10:00:00" },
        )
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun cardOpensAndClosesWithR9Labels() {
        val vm = viewModel(Repo(initial))
        vm.toggle(2)
        val card = vm.state.value.card!!
        assertEquals(2, vm.state.value.expanded)
        assertEquals("#۳", card.documentNumber)
        assertEquals("اصلاحی / برگشت وجه", card.correctionLabel)
        assertEquals("حذف", card.deleteLabel)
        assertFalse(card.locked)
        assertEquals("ملت", card.flowFrom)
        assertEquals("خوراک", card.flowTo)
        // سند اصلاح‌شده: قفل، دکمهٔ «سند اصلاحی #۴» و سطر «اصلاح‌شده در سند #۴».
        vm.toggle(1)
        val corrected = vm.state.value.card!!
        assertTrue(corrected.locked)
        assertEquals("سند اصلاحی #۴", corrected.linkedLabel)
        assertEquals(3, corrected.linkedPosition)
        assertEquals("اصلاح‌شده در سند #۴", corrected.correctedNote?.text)
        // اصلاحیه: «لغو اصلاحی» و سطر «سند اصلاحی عطف به #۲».
        vm.toggle(3)
        val reversal = vm.state.value.card!!
        assertTrue(reversal.cancel)
        assertEquals("لغو اصلاحی", reversal.deleteLabel)
        assertNull(reversal.correctionLabel)
        assertEquals("سند اصلاحی عطف به #۲", reversal.reversalNote?.text)
        vm.toggle(3)
        assertNull(vm.state.value.expanded)
        assertNull(vm.state.value.card)
    }

    @Test
    fun deleteAsksThenShowsUndoToastAndUndoRestoresThePosition() {
        val repo = Repo(initial)
        val vm = viewModel(repo)
        vm.toggle(2)
        vm.requestDelete(2)
        val dialog = vm.state.value.deleteDialog!!
        assertEquals("حذف سند شماره #۳", dialog.title)
        assertEquals("ناهار", dialog.subtitle)
        assertTrue(dialog.dateText, dialog.dateText.contains("۱۵ آذر ۱۴۰۵"))
        vm.closeDelete()
        assertNull(vm.state.value.deleteDialog)
        assertEquals(4, repo.docs.size)
        vm.requestDelete(2)
        vm.confirmDelete()
        assertEquals(listOf("حقوق", "نان", "برگشت نان"), repo.docs.map { it.title })
        val toast = vm.state.value.toast!!
        assertEquals("سند شماره #۳ حذف شد", toast.text)
        assertEquals(TransactionToastUi.UNDO_MS, toast.durationMs)
        assertNull(vm.state.value.expanded)
        assertNull(vm.state.value.deleteDialog)
        vm.consumeToast()
        assertNull(vm.state.value.toast)
        var done = 0
        vm.undo(toast.undo!!) { done++ }
        assertEquals(1, done)
        assertEquals(initial, repo.docs)
        assertEquals(0, stored.writes)
    }

    @Test
    fun lockedDocumentShowsTheNoticeInsteadOfTheDialog() {
        val repo = Repo(initial)
        val vm = viewModel(repo)
        vm.toggle(1)
        vm.requestDelete(1)
        assertNull(vm.state.value.deleteDialog)
        assertEquals("این سند، سند پیوست دارد", vm.state.value.notice?.title)
        assertEquals(listOf("سند اصلاحی #4"), vm.state.value.notice?.lines)
        vm.closeNotice()
        assertNull(vm.state.value.notice)
        assertEquals(4, repo.docs.size)
    }

    @Test
    fun cancellingTheCorrectionRemovesItAndFreesTheParent() {
        val repo = Repo(initial)
        val vm = viewModel(repo)
        vm.toggle(3)
        vm.requestDelete(3)
        val dialog = vm.state.value.cancelDialog!!
        assertEquals("لغو اصلاحی؟", dialog.title)
        assertEquals("تأیید لغو اصلاحی", dialog.confirm)
        assertEquals("سند #4 · مبلغ ۵۰,۰۰۰ ریال · پیوست به #2", dialog.reference)
        vm.closeCancel()
        assertNull(vm.state.value.cancelDialog)
        vm.requestCancel(3)
        assertNotNull(vm.state.value.cancelDialog)
        vm.confirmCancel()
        assertNull(vm.state.value.cancelDialog)
        assertNull(vm.state.value.toast)
        assertEquals(listOf("حقوق", "نان", "ناهار"), repo.docs.map { it.title })
        assertNull(repo.docs[1].reversedByDocNumber)
        assertEquals(0, stored.writes)
    }

    /** B231: ترک زبانهٔ «تراکنش‌ها» با زبانه‌های پایین کارت باز را می‌بندد؛ درخواست پیمایش کهنه هم پاک می‌شود. */
    @Test
    fun b231CollapseClosesTheOpenCardAndForgetsTheStaleScroll() {
        val vm = viewModel(Repo(initial))
        vm.focus(2)
        assertEquals(2, vm.state.value.expanded)
        vm.keepDepth(120)
        vm.collapse()
        assertNull(vm.state.value.expanded)
        assertNull(vm.state.value.card)
        assertNull(vm.state.value.scrollIndex)
        vm.toggle(2)
        assertEquals(2, vm.state.value.expanded)
    }
}
