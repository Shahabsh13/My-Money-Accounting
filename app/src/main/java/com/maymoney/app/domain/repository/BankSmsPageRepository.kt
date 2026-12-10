package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord

/** خواندن فقط-خواندنی دادهٔ صفحهٔ «پیامبانک هوشمند» (۵l). هیچ متد نوشتنی ندارد. */
interface BankSmsPageRepository {
    /** پیامک‌های صندوق (`bank_sms`) به ترتیب اصلی `hesabno:payambank:inbox`. */
    suspend fun getMessages(): List<BankSmsRecord>

    /** سرفصل‌های `hesabno:accounts_v5` با `bankName` برای تطبیق بانک. */
    suspend fun getAccounts(): List<BankSmsBankAccount>
}
