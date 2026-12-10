package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.BankSmsPageSource
import com.maymoney.app.domain.repository.BankSmsPageRepository

/**
 * دادهٔ فقط-خواندنی صفحهٔ «پیامبانک هوشمند» (۵l): پیامک‌های ذخیره‌شده و سرفصل‌ها. هیچ چیز نمی‌نویسد و پیامک گوشی را
 * نمی‌خواند؛ نما را [BankSmsPageRules.view] بدون دیتابیس می‌سازد. کار دیتابیس روی Dispatcher خود مخزن است.
 */
class GetBankSmsPageUseCase(private val repository: BankSmsPageRepository) {
    suspend operator fun invoke(today: String): BankSmsPageSource =
        BankSmsPageSource(messages = repository.getMessages(), accounts = repository.getAccounts(), today = today)
}
