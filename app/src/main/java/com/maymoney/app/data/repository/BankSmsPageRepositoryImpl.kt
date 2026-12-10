package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.BankSmsDao
import com.maymoney.app.data.mapper.BankSmsPageMapper
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BankSmsPageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * خواندن فقط-خواندنی جدول `bank_sms` و سرفصل‌های `hesabno:accounts_v5` برای صفحهٔ «پیامبانک هوشمند» (۵l). هیچ متد
 * نوشتنی صدا زده نمی‌شود و پیامک گوشی خوانده نمی‌شود؛ فقط همان دادهٔ مهاجرت‌شده نمایش داده می‌شود.
 */
class BankSmsPageRepositoryImpl(
    private val dao: BankSmsDao,
    private val accounts: AccountRepository,
) : BankSmsPageRepository {
    override suspend fun getMessages(): List<BankSmsRecord> =
        withContext(Dispatchers.IO) { dao.getAll().map(BankSmsPageMapper::record) }

    override suspend fun getAccounts(): List<BankSmsBankAccount> =
        withContext(Dispatchers.IO) { accounts.getBySource(ACCOUNTS_KEY).map(BankSmsPageMapper::account) }

    private companion object {
        const val ACCOUNTS_KEY = "hesabno:accounts_v5"
    }
}
