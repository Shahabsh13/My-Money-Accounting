package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.BankBalance
import com.maymoney.app.domain.model.HomeBank
import com.maymoney.app.domain.repository.BankLogoRepository

/** ردیف‌های ویجت «حساب‌های بانکی» با لوگوی `Pa`: `yk(name)`، رنگ `bgColor` و لوگوی رسمی نام کوتاه. */
class GetHomeBanksUseCase(private val logos: BankLogoRepository) {
    suspend operator fun invoke(banks: List<BankBalance>): List<HomeBank> = banks.map { bank ->
        val info = BankCatalog.find(bank.name)
        HomeBank(
            name = bank.name,
            balance = bank.balance,
            background = info?.background ?: DEFAULT_BACKGROUND,
            logo = info?.let { logos.logo(it.shortName) },
            accountId = bank.account?.id?.text,
        )
    }

    private companion object {
        const val DEFAULT_BACKGROUND = 0xFFF1F5F9
    }
}
