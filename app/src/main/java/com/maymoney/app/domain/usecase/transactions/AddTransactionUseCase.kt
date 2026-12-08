package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AddTransactionResult
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionWriteRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * ثبت سند ساده (مرحلهٔ ۵د، **آزمایشی و فقط پیش‌نمایش debug**): اعتبارسنجی مثل WebView و نوشتن فقط در پایگاه دادهٔ
 * Native از طریق [TransactionWriteRepository]؛ هرگز به `kv_store`/WebView نمی‌نویسد. [clock] زمان میلی‌ثانیه‌ای برای
 * شناسه (مثل `__hesabnoNextId` = `Date.now()` یکنوا) و [timeOfDay] زمان «HH:mm:ss» (`lh`).
 */
class AddTransactionUseCase(
    private val list: TransactionListRepository,
    private val accounts: LedgerAccountsSource,
    private val writer: TransactionWriteRepository,
    private val clock: () -> Long,
    private val timeOfDay: () -> String,
) {
    private var lastId = 0L

    /** حساب‌های فعال برای انتخابگرها. */
    suspend fun accounts(): List<Account> = accounts.accounts()

    /** شمارهٔ سند بعدی برای نشان «سند #». */
    suspend fun nextDocumentNumber(): Long = AddTransactionRules.nextDocumentNumber(list.getListKeys())

    /** اعتبارسنجی و (فقط اگر بی‌خطا) نوشتن سند. [today] تاریخ امروز برای وقتی تاریخ فرم معتبر نیست. */
    suspend fun submit(draft: TransactionDraft, today: String): AddTransactionResult {
        val errors = AddTransactionRules.validate(draft, accounts.accounts())
        if (errors.isNotEmpty()) return AddTransactionResult.Invalid(errors)
        var id = clock()
        if (id <= lastId) id = lastId + 1
        lastId = id
        val transaction = AddTransactionRules.build(draft, id, nextDocumentNumber(), timeOfDay(), today)
        return AddTransactionResult.Saved(writer.append(transaction))
    }
}
