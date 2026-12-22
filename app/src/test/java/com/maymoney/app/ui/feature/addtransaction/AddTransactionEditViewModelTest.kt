package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LinkedDocumentNotice
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionEditRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionWriteRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.AddTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.EditTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.GetPickerAccountsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * فرم ویرایش سند (فاز C، C-1): سربرگ «ویرایش …»، «سند #»، «ذخیره تغییرات سند #N ✓»، ذخیره در همان ترتیب با تاریخ خام دست‌نخورده،
 * پنجرهٔ تأیید حذف و قفل اسناد مرتبط 201؛ فقط از راه مخزن Native و هیچ نوشتن در `stored_values`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AddTransactionEditViewModelTest {
    private fun account(id: Int, group: String, name: String) = Account(
        sourceKey = "hesabno:accounts_v5", position = id, id = LegacyId(id.toString(), true), group = group, code = "5$id",
        name = name, picture = null, parentId = null, active = true, pinned = null, system = null, locked = null, initialBalance = null,
        nature = null, extraJson = "{\"parentId\":null}",
    )

    private val accounts = listOf(account(1, "bank", "ملت"), account(2, "cash", "صندوق"), account(10, "expense", "خوراک"))

    private fun doc(position: Int, number: Int, extra: String? = null, reversalOf: Int? = null) = Transaction(
        position = position, id = LegacyId("${1000 + number}", true), documentNumber = LegacyId("$number", true), title = "نان",
        category = "خوراک", amount = 250_000, date = "1405/9/7", time = "08:00:00", type = "expense", method = "normal", account = "ملت",
        destinationAccount = null, project = null, familyMember = null, notes = null, description = null, hasManualDescription = false,
        attachment = null, isCompound = null, compoundSourcesJson = null, compoundDestinationsJson = null, isReversal = reversalOf?.let { true },
        reversalOfDocNumber = reversalOf?.let { LegacyId("$it", true) }, reversedByDocNumber = null, feeAmount = null, feeAccount = null,
        isRefundReceipt = null, refundCategoryGroup = null, check = null, extraJson = extra,
    )

    private class Repo(var docs: MutableList<Transaction>) : TransactionEditRepository {
        val replaced = mutableListOf<Transaction>()
        val deleted = mutableListOf<Int>()
        override suspend fun getAt(position: Int) = docs.firstOrNull { it.position == position }
        override suspend fun getReferenceCandidates() = docs.filter { it.reversalOfDocNumber != null || it.reversedByDocNumber != null || it.extraJson != null }
        override suspend fun getByDocumentKeys(keys: List<String>) = docs.filter { it.documentNumber?.text in keys || it.id?.text in keys }
        override suspend fun replaceAt(position: Int, transaction: Transaction) = transaction.also { replaced += it }
        override suspend fun deleteAt(position: Int, updated: List<Transaction>) {
            deleted += position
        }
        override suspend fun getWithLegsAt(position: Int) = getAt(position)
        override suspend fun restoreDeleted(deleted: Transaction, previous: List<Transaction>) = error("undo runs in the host")
        override suspend fun cancelLinked(plan: com.maymoney.app.domain.model.LinkedCancelPlan) = error("cancel is a list action")
    }

    private object NoLogos : BankLogoRepository {
        override suspend fun logo(shortName: String): ByteArray? = null
    }

    private class Accounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    private class Keys : TransactionListRepository {
        override suspend fun getListKeys() = emptyList<TransactionListKey>()
        override suspend fun searchPositions(raw: String, ascii: String, num: String) = emptySet<Int>()
    }

    private object NoWrites : TransactionWriteRepository {
        override suspend fun append(transaction: Transaction): Transaction = error("edit must not add a document")
    }

    private class Stored : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = if (storageKey == "hesabno:theme") StoredValue(storageKey, "light") else null
        override suspend fun getAll() = emptyList<StoredValue>()
        override suspend fun save(value: StoredValue) { writes++ }
    }

    private val stored = Stored()
    private val today = JalaliDate(1405, 9, 17)

    private fun viewModel(repo: Repo): AddTransactionViewModel {
        val source = LedgerAccountsSource(Accounts(accounts))
        return AddTransactionViewModel(
            AddTransactionUseCase(Keys(), source, NoWrites, { 1L }, { "09:05:07" }),
            stored,
            { today },
            GetPickerAccountsUseCase(source, NoLogos, AccountExtraFields::isExplicitRoot, AccountExtraFields::description, AccountExtraFields::bankName),
            editTransaction = EditTransactionUseCase(repo, source, TransactionExtraFields::references) { "10:00:00" },
        )
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun editOpensWithTheDocumentAndSavesInPlace() {
        val repo = Repo(mutableListOf(doc(0, 14, extra = "{\"loanId\":3}")))
        val vm = viewModel(repo)
        var opened = 0
        vm.requestEdit(0, onOpened = { opened++ }, onLocked = { _, _ -> error("not locked") })
        assertEquals(1, opened)
        val s = vm.state.value
        assertTrue(s.editing)
        assertEquals("ویرایش ثبت پرداخت", s.title)
        assertEquals("ویرایش مشخصات و اقلام سند حسابداری شماره ۱۴", s.subtitle)
        assertEquals("سند #۱۴", s.documentBadge)
        assertEquals("ذخیره تغییرات سند #۱۴ ✓", s.submitLabel)
        assertEquals("خوراک", s.partyName)
        assertEquals("ملت", s.walletName)
        assertEquals("", s.description)
        assertEquals("light", s.themeRaw)
        // `autoFocus` فیلد مبلغ: صفحه‌کلید مبلغ با ارقام سند باز است.
        assertEquals(1, s.keypad?.field)
        vm.keypadClose()

        vm.setDescription("نان سنگک")
        vm.submit()
        assertTrue(vm.state.value.saved)
        // C-1b: پیام `Pe` ویرایش بی «✓» پایانی و بی «برگرداندن».
        assertEquals("سند شماره #۱۴ با موفقیت ویرایش شد", vm.state.value.toast?.text)
        assertNull(vm.state.value.toast?.undo)
        vm.consumeToast()
        assertNull(vm.state.value.toast)
        val saved = repo.replaced.single()
        assertEquals(0, saved.position)
        // تاریخ دست‌نخورده همان رشتهٔ خام ذخیره‌شده است.
        assertEquals("1405/9/7", saved.date)
        assertEquals("نان سنگک", saved.title)
        assertEquals("08:00:00", saved.time)
        assertEquals("{\"loanId\":3}", saved.extraJson)
        assertEquals(0, stored.writes)
    }

    @Test
    fun changedDateIsStoredPaddedAndDeleteAsksFirst() {
        val repo = Repo(mutableListOf(doc(0, 14)))
        val vm = viewModel(repo)
        vm.requestEdit(0, onOpened = {}, onLocked = { _, _ -> error("not locked") })
        vm.previousDay()
        assertEquals("1405/09/06", vm.state.value.dateRaw)

        vm.openDeleteConfirm()
        assertEquals(TransactionDeleteConfirmUi("حذف سند شماره #۱۴", "نان"), vm.state.value.deleteConfirm)
        vm.closeDeleteConfirm()
        assertNull(vm.state.value.deleteConfirm)
        assertTrue(repo.deleted.isEmpty())
        vm.openDeleteConfirm()
        vm.confirmDelete()
        assertEquals(listOf(0), repo.deleted)
        assertTrue(vm.state.value.deleted)
        // C-1b: «سند شماره #۱۴ حذف شد» با «برگرداندن» (سند پیش از حذف) و ۶ ثانیه.
        assertEquals("سند شماره #۱۴ حذف شد", vm.state.value.toast?.text)
        assertEquals(0, vm.state.value.toast?.undo?.deleted?.position)
        assertEquals(6000L, vm.state.value.toast?.durationMs)
        assertNull(vm.state.value.deleteConfirm)
    }

    @Test
    fun lockedDocumentOnlyShowsTheNotice() {
        val repo = Repo(mutableListOf(doc(0, 4), doc(1, 5, reversalOf = 4)))
        val vm = viewModel(repo)
        var notice: LinkedDocumentNotice? = null
        var opened = false
        vm.requestEdit(0, onOpened = { opened = true }, onLocked = { n, theme -> notice = n; assertEquals("light", theme) })
        assertFalse(opened)
        assertEquals(listOf("سند اصلاحی #5"), notice!!.lines)
        // C-2: سند اصلاحی دیگر «unsupported» نیست؛ فرم «ثبت سند اصلاحی» (`f.isReversal`) با فیلدهای قفل باز می‌شود.
        var unsupported: String? = null
        vm.requestEdit(1, onOpened = { opened = true }, onLocked = { _, _ -> error("not locked") }, onUnsupported = { unsupported = it })
        assertTrue(opened)
        assertNull(unsupported)
        val s = vm.state.value
        assertTrue(s.editing)
        assertEquals("ثبت سند اصلاحی", s.title)
        assertEquals("اصلاح و خنثی‌سازی اقلام سند حسابداری شماره ۴", s.subtitle)
        assertEquals("سند #۵", s.documentBadge)
        assertEquals("ثبت نهایی سند اصلاحیه #۴ ✓", s.submitLabel)
        assertEquals("عطف به سند #۴", s.correction?.reversalBadge)
        assertEquals(true, s.correction?.locked)
        assertFalse(s.modeLocked)
        // فیلدهای فرم اصلاحی قفل‌اند: صفحه‌کلید مبلغ باز نمی‌شود و شرح عوض نمی‌شود.
        assertNull(s.keypad)
        vm.setDescription("x")
        assertEquals(s.description, vm.state.value.description)
    }
}
