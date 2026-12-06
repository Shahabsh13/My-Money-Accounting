package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.LegacyId

/** مخزن [Installment]؛ قرارداد دامنه که لایهٔ داده پیاده می‌کند. */
interface InstallmentRepository : ListRepository<Installment> {
    /** اقساط یک وام بر اساس شناسهٔ JS آن. */
    suspend fun getForLoan(loanId: LegacyId): List<Installment>
}
