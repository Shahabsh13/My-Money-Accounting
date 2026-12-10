package com.maymoney.app.domain.usecase.loans

import com.maymoney.app.domain.model.LoanPageSource
import com.maymoney.app.domain.repository.LoanPageRepository

/**
 * دادهٔ فقط-خواندنی صفحهٔ «وام‌ها و تسهیلات» (۵j): وام‌ها و اقساط به ترتیب اصلی و [today] (امروز تهران، `Rt`).
 * هیچ چیز نمی‌نویسد؛ نماهای زبانه/فیلتر/زمان‌بندی را [LoanPageRules.view] بدون دیتابیس می‌سازد.
 */
class GetLoanPageUseCase(private val repository: LoanPageRepository) {
    suspend operator fun invoke(today: String): LoanPageSource =
        LoanPageSource(repository.getLoans(), repository.getInstallments(), today)
}
