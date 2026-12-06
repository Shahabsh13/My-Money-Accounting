package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.repository.AccountRepository

/**
 * فهرست سرفصل‌هایی که قواعد مانده روی آن اجرا می‌شوند: کلید فعال `hesabno:accounts_v5` به ترتیب اصلی
 * (فهرست کوچک است و کامل خوانده می‌شود؛ اسناد هرگز کامل لود نمی‌شوند).
 */
class LedgerAccountsSource(private val accountRepository: AccountRepository) {
    /** سرفصل‌های فعال به ترتیب اصلی آرایهٔ JS. */
    suspend fun accounts(): List<Account> = accountRepository.getBySource(ACCOUNTS_KEY)

    companion object {
        /** کلید ذخیرهٔ سرفصل‌ها در نسخهٔ WebView. */
        const val ACCOUNTS_KEY = "hesabno:accounts_v5"
    }
}
