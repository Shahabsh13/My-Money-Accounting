package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LinkedCancelPlan
import com.maymoney.app.domain.model.ProjectFamilyEntry
import com.maymoney.app.domain.model.ProjectFamilyMetaRecord
import com.maymoney.app.domain.model.RefundSavePlan
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.CorrectionWriteRepository
import com.maymoney.app.domain.repository.ProjectFamilyPageRepository
import com.maymoney.app.domain.repository.ShortcutWriteRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionAttachmentRepository
import com.maymoney.app.domain.repository.TransactionEditRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionWriteRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.AddTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.CorrectionDocumentUseCase
import com.maymoney.app.domain.usecase.transactions.EditTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.GetPickerAccountsUseCase
import com.maymoney.app.domain.usecase.transactions.TransactionMoreOptionsRules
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
 * فاز C (C-2): ViewModel فرم سند با سند مرکب (زبانه، ردیف‌ها، انتخابگر و صفحه‌کلید ردیف، جعبهٔ تراز)، «گزینه‌ها و امکانات بیشتر»
 * (یادآوری Native، پروژه/عضو، میانبر)، پیوست و فرم «ثبت سند اصلاحی» با پنل «برگشت وجه» از راه [CorrectionDocumentUseCase].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DocumentFormViewModelTest {
    private fun account(id: Int, group: String, name: String, parent: Int? = null) = Account(
        sourceKey = "hesabno:accounts_v5", position = id, id = LegacyId(id.toString(), true), group = group, code = "5$id",
        name = name, picture = null, parentId = parent?.let { LegacyId(it.toString(), true) }, active = true, pinned = null, system = null,
        locked = null, initialBalance = null, nature = null, extraJson = "{\"parentId\":${parent ?: "null"}}",
    )

    private val accounts = listOf(account(1, "bank", "ملت"), account(2, "cash", "صندوق"), account(10, "expense", "خوراک"), account(11, "expense", "کرایه"))

    private fun doc(position: Int, number: Int) = Transaction(
        position = position, id = LegacyId("${1000 + number}", true), documentNumber = LegacyId("$number", true), title = "نان",
        category = "خوراک", amount = 250_000, date = "1405/09/07", time = "08:00:00", type = "expense", method = "normal", account = "ملت",
        destinationAccount = null, project = null, familyMember = null, notes = null, description = null, hasManualDescription = false,
        attachment = null, isCompound = null, compoundSourcesJson = null, compoundDestinationsJson = null, isReversal = null,
        reversalOfDocNumber = null, reversedByDocNumber = null, feeAmount = null, feeAccount = null,
        isRefundReceipt = null, refundCategoryGroup = null, check = null, extraJson = null,
    )

    /** سندها در حافظه: خواندن ویرایش و نوشتن سند اصلاحی/رسید. */
    private class Repo(val docs: MutableList<Transaction>) : TransactionEditRepository, CorrectionWriteRepository, TransactionWriteRepository {
        val appended = mutableListOf<Transaction>()
        val corrections = mutableListOf<Transaction>()
        val refunds = mutableListOf<RefundSavePlan>()
        override suspend fun getAt(position: Int) = docs.firstOrNull { it.position == position }
        override suspend fun getReferenceCandidates() = docs.filter { it.reversalOfDocNumber != null || it.reversedByDocNumber != null }
        override suspend fun getByDocumentKeys(keys: List<String>) = docs.filter { it.documentNumber?.text in keys || it.id?.text in keys }
        override suspend fun replaceAt(position: Int, transaction: Transaction) = transaction
        override suspend fun deleteAt(position: Int, updated: List<Transaction>) = Unit
        override suspend fun getWithLegsAt(position: Int) = getAt(position)
        override suspend fun restoreDeleted(deleted: Transaction, previous: List<Transaction>) = Unit
        override suspend fun cancelLinked(plan: LinkedCancelPlan) = Unit
        override suspend fun append(transaction: Transaction) = transaction.also { appended += it }
        override suspend fun saveCorrection(correction: Transaction, replacePosition: Int?, targetPositions: List<Int>, reversedBy: LegacyId?) =
            correction.also { corrections += it }
        override suspend fun saveRefund(plan: RefundSavePlan) = plan.receipt.also { refunds += plan }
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

    private class Stored(private val values: MutableMap<String, String> = mutableMapOf()) : StoredValueRepository {
        val saved = mutableListOf<StoredValue>()
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) {
            saved += value
            values[value.storageKey] = value.rawValue
        }
    }

    private class Shortcuts : ShortcutWriteRepository {
        val items = mutableListOf<Shortcut>()
        override suspend fun count() = items.size
        override suspend fun append(shortcut: Shortcut) {
            items += shortcut
        }
    }

    private class Attachments : TransactionAttachmentRepository {
        val store = mutableMapOf<String, String>()
        override suspend fun save(id: String, dataUrl: String) = true.also { store[id] = dataUrl }
        override suspend fun read(id: String) = store[id]
    }

    private class Projects : ProjectFamilyPageRepository {
        override suspend fun getProjects() = listOf(ProjectFamilyEntry(0, "ویلا", "ویلا"), ProjectFamilyEntry(1, null, "{}"))
        override suspend fun getFamilyMembers() = emptyList<ProjectFamilyEntry>()
        override suspend fun getLegacyFamilyMembers() = listOf(ProjectFamilyEntry(0, "سارا", "سارا"))
        override suspend fun getProjectMeta() = emptyList<ProjectFamilyMetaRecord>()
        override suspend fun getFamilyMemberMeta() = emptyList<ProjectFamilyMetaRecord>()
        override suspend fun getDocumentProjects() = emptyList<String>()
        override suspend fun getDocumentFamilyMembers() = emptyList<String>()
    }

    private val today = JalaliDate(1405, 9, 17)
    private val shortcuts = Shortcuts()
    private val attachments = Attachments()

    private fun viewModel(repo: Repo, stored: Stored = Stored()): AddTransactionViewModel {
        val source = LedgerAccountsSource(Accounts(accounts))
        var clock = 1_700_000_000_000L
        return AddTransactionViewModel(
            AddTransactionUseCase(Keys(), source, repo, { clock++ }, { "09:05:07" }, attachments, shortcuts),
            stored,
            { today },
            GetPickerAccountsUseCase(source, NoLogos, AccountExtraFields::isExplicitRoot, AccountExtraFields::description, AccountExtraFields::bankName),
            editTransaction = EditTransactionUseCase(repo, source, TransactionExtraFields::references, attachments = attachments) { "10:00:00" },
            correctionDocument = CorrectionDocumentUseCase(
                repo, Keys(), source, repo, TransactionExtraFields::references, { emptyList() }, { clock++ }, { "10:00:00" }, attachments,
            ),
            projectFamily = Projects(),
        )
    }

    /** کلید انتخابگر برای حساب [name] (فهرست تخت، سنجاق‌شده یا زیرمجموعه‌ها). */
    private fun pick(vm: AddTransactionViewModel, name: String) {
        val p = vm.state.value.pickerState!!
        val all = p.pinned + p.flat + p.parents.flatMap { listOf(it.item) + it.children }
        vm.choose(all.first { it.name == name }.key)
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun compoundTabLegsPickerKeypadAndBalance() {
        val repo = Repo(mutableListOf())
        val vm = viewModel(repo)
        vm.open("expense")
        vm.keypadClose()
        vm.setCompound(true)
        var s = vm.state.value
        assertTrue(s.compoundOn)
        assertEquals("ثبت پرداخت مرکب (چندطرفه)", s.title)
        assertEquals("پرداخت همزمان از چند حساب به چند هزینه/طرف‌حساب با تراز خودکار", s.subtitle)
        assertEquals("تکمیل و ثبت سند مرکب", s.submitLabel)
        val form = s.compound!!
        assertEquals(listOf("سرفصل‌های هزینه (بابت):", "بانک و صندوق (پرداخت از):"), form.sections.map { it.title })
        assertEquals("+ انتخاب سرفصل هزینه...", form.sections[0].legs[0].placeholder)
        assertEquals("ناتراز", form.stripText)
        assertEquals(null, form.stripSide)
        assertFalse(form.sections[0].legs[0].removable)

        vm.openLegPicker(false, 0)
        assertEquals(3, vm.state.value.picker)
        assertEquals("انتخاب سرفصل هزینه / به حساب (ردیف ۱)", vm.state.value.pickerState?.title)
        pick(vm, "خوراک")
        vm.openLegKeypad(false, 0)
        assertEquals(3, vm.state.value.keypad?.field)
        vm.keypadDigits("250000")
        vm.keypadConfirm()
        vm.openLegPicker(true, 0)
        assertEquals("انتخاب حساب پرداخت / از حساب (ردیف ۱)", vm.state.value.pickerState?.title)
        pick(vm, "ملت")
        vm.openLegKeypad(true, 0)
        vm.keypadDigits("250000")
        vm.keypadConfirm()

        s = vm.state.value
        assertTrue(s.compound!!.balanced)
        assertEquals("خوراک", s.compound!!.sections[0].legs[0].name)
        assertEquals("سند تراز است ✓", s.compound!!.stripText)
        assertEquals(null, s.compound!!.stripSide)
        assertEquals("ثبت نهایی پرداخت مرکب (تراز شده) ✓", s.submitLabel)

        vm.addLeg(true)
        assertEquals(2, vm.state.value.compound!!.sections[1].legs.size)
        assertTrue(vm.state.value.compound!!.sections[1].legs.all { it.removable })
        assertFalse(vm.state.value.compound!!.balanced)
        // N19: ردیف خالی ⇒ ناتراز بی اختلاف (هر دو جمع ۲۵۰,۰۰۰) ⇒ «ناتراز» بی طرف بزرگ‌تر.
        assertEquals("ناتراز", vm.state.value.compound!!.stripText)
        assertEquals(null, vm.state.value.compound!!.stripSide)
        vm.removeLeg(true, 1)
        assertTrue(vm.state.value.compound!!.balanced)

        vm.submit()
        val saved = repo.appended.single()
        assertEquals(true, saved.isCompound)
        assertEquals("پرداخت مرکب", saved.category)
        assertEquals(250_000L, saved.amount)
        assertTrue(vm.state.value.saved)

        // برگشت به زبانهٔ ساده: سربرگ و برچسب ثبت سند ساده.
        vm.open("expense")
        vm.setCompound(true)
        vm.setCompound(false)
        assertEquals("ثبت پرداخت", vm.state.value.title)
        assertEquals("ثبت سند هزینه", vm.state.value.submitLabel)
        assertNull(vm.state.value.compound)
    }

    @Test
    fun moreOptionsRememberProjectMemberAndShortcut() {
        val repo = Repo(mutableListOf())
        val stored = Stored(mutableMapOf(TransactionMoreOptionsRules.ALWAYS_OPEN_KEY to "true"))
        val vm = viewModel(repo, stored)
        vm.open("expense")
        vm.keypadClose()
        var more = vm.state.value.more
        // مقدار مهاجرت‌شدهٔ WebView فقط خوانده می‌شود.
        assertTrue(more.open)
        assertTrue(more.alwaysOpen)
        assertEquals(listOf("ویلا"), more.projects)
        assertEquals(listOf("سارا"), more.members)
        vm.toggleAlwaysOpen()
        assertEquals(StoredValue(AddTransactionViewModel.NATIVE_ALWAYS_OPEN_KEY, "false"), stored.saved.single())
        vm.openOptionSheet("project")
        assertEquals("project", vm.state.value.more.sheet)
        vm.chooseOption("ویلا")
        vm.openOptionSheet("member")
        vm.chooseOption("سارا")
        vm.toggleShortcut()
        vm.setShortcutName("نان روزانه")
        more = vm.state.value.more
        assertEquals("ویلا", more.project)
        assertEquals("سارا", more.member)
        assertNull(more.sheet)

        vm.setAmount("120000")
        vm.openPicker(1)
        pick(vm, "خوراک")
        vm.openPicker(2)
        pick(vm, "ملت")
        vm.submit()
        val saved = repo.appended.single()
        assertEquals("ویلا", saved.project)
        assertEquals("سارا", saved.familyMember)
        val shortcut = shortcuts.items.single()
        assertEquals("نان روزانه", shortcut.name)
        assertEquals("ویلا", shortcut.project)
        assertEquals(TransactionMoreOptionsRules.SHORTCUT_TOAST, vm.state.value.toast?.text)

        // کلید Native بر مقدار WebView مقدم است.
        val again = viewModel(Repo(mutableListOf()), stored)
        again.open("income")
        assertFalse(again.state.value.more.open)
    }

    @Test
    fun attachmentIsStoredAsRefAndCanBeRemoved() {
        val repo = Repo(mutableListOf())
        val vm = viewModel(repo)
        vm.open("expense")
        vm.keypadClose()
        val data = "data:image/png;base64,iVBORw0KGgo="
        vm.setAttachment("fish.png", data)
        assertEquals(AttachmentUi("fish.png", data, false), vm.state.value.attachment)
        vm.setViewer(true)
        assertTrue(vm.state.value.attachment.viewerOpen)
        vm.setViewer(false)
        vm.setAmount("5000")
        vm.openPicker(1)
        pick(vm, "خوراک")
        vm.openPicker(2)
        pick(vm, "ملت")
        vm.submit()
        val saved = repo.appended.single()
        assertTrue(saved.attachment!!.startsWith("attref:att_"))
        assertEquals(data, attachments.store.values.single())

        vm.open("expense")
        vm.setAttachment("a.png", data)
        vm.removeAttachment()
        assertEquals(AttachmentUi(), vm.state.value.attachment)
    }

    @Test
    fun correctionFormLocksFieldsAndSavesCorrection() {
        val repo = Repo(mutableListOf(doc(0, 4)))
        val vm = viewModel(repo)
        var opened = 0
        vm.requestCorrection(0) { opened++ }
        assertEquals(1, opened)
        val s = vm.state.value
        assertEquals("ثبت سند اصلاحی", s.title)
        assertEquals("اصلاح و خنثی‌سازی اقلام سند حسابداری شماره ۴", s.subtitle)
        assertEquals("ثبت نهایی سند اصلاحیه #۴ ✓", s.submitLabel)
        val c = s.correction!!
        assertEquals("عطف به سند #۴", c.reversalBadge)
        assertTrue(c.showTabs)
        assertTrue(c.correctionEnabled)
        assertTrue(c.refundEnabled)
        assertFalse(c.refundMode)
        assertTrue(c.locked)
        // فیلدها قفل‌اند.
        vm.openPicker(1)
        assertEquals(0, vm.state.value.picker)
        vm.setCompound(true)
        assertFalse(vm.state.value.compoundOn)

        vm.submit()
        val saved = repo.corrections.single()
        assertEquals(true, saved.isReversal)
        assertEquals("4", saved.reversalOfDocNumber?.text)
        assertTrue(vm.state.value.saved)
        assertEquals("سند اصلاحیه #۱ برای سند #۴ با موفقیت ثبت شد", vm.state.value.toast?.text)
    }

    @Test
    fun refundPanelValidatesAndSavesReceipt() {
        val repo = Repo(mutableListOf(doc(0, 4)))
        val vm = viewModel(repo)
        vm.requestCorrection(0) {}
        vm.setCorrectionMode(true)
        var c = vm.state.value.correction!!
        assertTrue(c.refundMode)
        assertFalse(c.locked)
        assertEquals("مرتبط با سند پرداختی #4", c.referenceText)
        assertEquals("۲۵۰,۰۰۰ ریال", c.remainingText)
        assertEquals("ملت", c.accountName)

        vm.openKeypad(4)
        vm.keypadDigits("300000")
        vm.keypadConfirm()
        assertEquals("۳۰۰,۰۰۰", vm.state.value.correction!!.amountText)
        vm.saveRefund()
        assertEquals("مبلغ از مانده قابل برگشت بیشتر است.", vm.state.value.correction!!.error)
        assertTrue(repo.refunds.isEmpty())

        vm.openKeypad(4)
        // صفحه‌کلید با مبلغ فعلی باز می‌شود (`activateInput`)؛ C پاک می‌کند.
        assertEquals("300000", vm.state.value.keypad?.display?.filter { it.isDigit() }?.let { com.maymoney.app.core.format.Numbers.normalizeDigits(it) })
        vm.keypadClear()
        vm.keypadDigits("100000")
        vm.keypadConfirm()
        assertNull(vm.state.value.correction!!.error)
        vm.setRefundDescription("مرجوعی")
        vm.saveRefund()
        assertNull(vm.state.value.correction!!.error)
        val plan = repo.refunds.single()
        assertEquals(100_000L, plan.receipt.amount)
        assertEquals(true, plan.receipt.isRefundReceipt)
        assertEquals("مرجوعی", plan.receipt.description)
        assertTrue(vm.state.value.saved)
        // «ثبت» عادی در حالت برگشت وجه کاری نمی‌کند.
        c = vm.state.value.correction!!
        assertTrue(c.refundMode)
    }
}
