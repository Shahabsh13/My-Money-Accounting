package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.model.PickerBankLogo
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.usecase.home.BankCatalog
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * سرفصل‌های انتخابگر درختی حساب (۵ه-۱، فقط-خواندنی از پایگاه دادهٔ Native) به ترتیب اصلی، با `parentId === null`
 * صریح، `description` و لوگوی `Pa` برای حساب‌های بانکی (`group == "bank" || bankName`؛ نام: `bankName || name`).
 */
class GetPickerAccountsUseCase(
    private val accounts: LedgerAccountsSource,
    private val logos: BankLogoRepository,
    private val isExplicitRoot: (Account) -> Boolean,
    private val description: (Account) -> String?,
    private val bankName: (Account) -> String?,
) {
    suspend operator fun invoke(): List<PickerAccount> {
        // فهرست سرفصل‌ها کوچک است؛ خواندن آن در مخزن روی Dispatchers.IO است و نگاشت همین‌جا انجام می‌شود.
        return accounts.accounts().map { account ->
            val bank = bankName(account)
            val logo = if (account.group == "bank" || bank != null) {
                val info = BankCatalog.find(bank ?: account.name)
                PickerBankLogo(info?.background ?: DEFAULT_BACKGROUND, info?.let { logos.logo(it.shortName) })
            } else {
                null
            }
            PickerAccount(account, isExplicitRoot(account), description(account), logo, bank)
        }
    }

    private companion object {
        const val DEFAULT_BACKGROUND = 0xFFF1F5F9
    }
}
