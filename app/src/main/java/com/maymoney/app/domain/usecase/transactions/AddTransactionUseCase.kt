package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AddTransactionResult
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.repository.ShortcutWriteRepository
import com.maymoney.app.domain.repository.TransactionAttachmentRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionWriteRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * ثبت سند (مرحلهٔ ۵د، **آزمایشی و فقط پیش‌نمایش debug**): اعتبارسنجی مثل WebView و نوشتن فقط در پایگاه دادهٔ Native از طریق
 * [TransactionWriteRepository]؛ هرگز به `kv_store`/WebView نمی‌نویسد. [clock] زمان میلی‌ثانیه‌ای برای شناسه (مثل
 * `__hesabnoNextId` = `Date.now()` یکنوا) و [timeOfDay] زمان «HH:mm:ss» (`lh`).
 *
 * فاز C (C-2): سند مرکب (`Bt`)، پیوست تصویر ([attachments]: data URL ⇒ `attref:`)، پروژه/عضو خانواده و «ذخیره به عنوان میانبر در
 * داشبورد» ([shortcuts]، شناسهٔ میانبر = شناسهٔ سند + ۱ مثل `__hesabnoNextId() + 1`).
 */
class AddTransactionUseCase(
    private val list: TransactionListRepository,
    private val accounts: LedgerAccountsSource,
    private val writer: TransactionWriteRepository,
    private val clock: () -> Long,
    private val timeOfDay: () -> String,
    private val attachments: TransactionAttachmentRepository? = null,
    private val shortcuts: ShortcutWriteRepository? = null,
) {
    private var lastId = 0L

    /** حساب‌های فعال برای انتخابگرها. */
    suspend fun accounts(): List<Account> = accounts.accounts()

    /** شمارهٔ سند بعدی برای نشان «سند #». */
    suspend fun nextDocumentNumber(): Long = AddTransactionRules.nextDocumentNumber(list.getListKeys())

    /** شناسهٔ یکنوای تازه (`__hesabnoNextId`). */
    fun nextId(): Long {
        var id = clock()
        if (id <= lastId) id = lastId + 1
        lastId = id
        return id
    }

    /**
     * اعتبارسنجی و (فقط اگر بی‌خطا) نوشتن سند. [today] تاریخ امروز برای وقتی تاریخ فرم معتبر نیست؛ [money] قالب مبلغ پیام ناترازی؛
     * [shortcutName] غیر null یعنی کلید «ذخیره به عنوان میانبر» روشن است (متن نام، شاید خالی).
     */
    suspend fun submit(
        draft: TransactionDraft,
        today: String,
        money: (Long) -> String = ::defaultMoney,
        shortcutName: String? = null,
    ): AddTransactionResult {
        val all = accounts.accounts()
        val errors = AddTransactionRules.validateAny(draft, all, money)
        if (errors.isNotEmpty()) return AddTransactionResult.Invalid(errors)
        val id = nextId()
        val stored = draft.copy(attachment = storeAttachment(draft.attachment))
        val transaction = AddTransactionRules.buildAny(stored, id, nextDocumentNumber(), stored.time?.takeIf { it.isNotEmpty() } ?: timeOfDay(), today, all)
        val saved = writer.append(transaction)
        val store = shortcuts
        val shortcutSaved = shortcutName != null && store != null && run {
            val position = store.count()
            val shortcut = when {
                draft.compound -> TransactionMoreOptionsRules.compoundShortcut(draft, shortcutName, transaction.title.orEmpty(), id + 1, position)
                // C-4b: میانبر سند چک `from: Gt || E?.name` = حساب سند (حساب سیستمی یا بانک وصول).
                CheckFormRules.applies(draft) -> TransactionMoreOptionsRules.simpleShortcut(draft, shortcutName, transaction.title.orEmpty(), id + 1, position)
                    .copy(fromAccount = transaction.account?.takeIf { it.isNotEmpty() } ?: draft.wallet?.name)
                else -> TransactionMoreOptionsRules.simpleShortcut(draft, shortcutName, transaction.title.orEmpty(), id + 1, position)
            }
            store.append(shortcut)
            true
        }
        return AddTransactionResult.Saved(saved, shortcutSaved)
    }

    /**
     * «ذخیره به عنوان میانبر در داشبورد» پس از ویرایش سند یا ثبت سند اصلاحی (`R && c({id: __hesabnoNextId() + 1, …})`)؛ false وقتی
     * انبار میانبر نیست.
     */
    suspend fun createShortcut(draft: TransactionDraft, name: String, title: String): Boolean {
        val store = shortcuts ?: return false
        val position = store.count()
        val id = nextId() + 1
        store.append(
            if (draft.compound) TransactionMoreOptionsRules.compoundShortcut(draft, name, title, id, position)
            else TransactionMoreOptionsRules.simpleShortcut(draft, name, title, id, position),
        )
        return true
    }

    /** data URL تازه ⇒ نوشتن در انبار Native و مرجع `attref:` (`__hesabnoSaveAttachment`)؛ بقیه همان. */
    suspend fun storeAttachment(value: String?): String? = storeAttachment(value, attachments)

    companion object {
        /** `Ze` بی تنظیم جداکننده: ارقام فارسی، «،» و « ریال». */
        fun defaultMoney(value: Long): String {
            val grouped = kotlin.math.abs(value).toString().reversed().chunked(3).joinToString("،").reversed()
            return (if (value < 0) "-" else "") + com.maymoney.app.domain.JalaliCalendar.toPersianDigits(grouped) + " ریال"
        }

        /** مشترک ثبت و ویرایش: data URL ⇒ نوشتن با شناسهٔ محتوایی و `attref:`؛ بی انبار ⇒ همان مقدار. */
        suspend fun storeAttachment(value: String?, store: TransactionAttachmentRepository?): String? {
            if (store == null) return value
            var ref: String? = null
            val final = AttachmentRules.finalValue(value) { data -> AttachmentRules.refFor(data).also { ref = it } }
            val saved = ref
            if (saved != null && value != null) store.save(AttachmentRules.sanitizeId(saved), value.trim())
            return final
        }
    }
}
