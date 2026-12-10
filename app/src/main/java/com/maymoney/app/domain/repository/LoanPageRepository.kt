package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.Loan

/** خواندن فقط-خواندنی دادهٔ صفحهٔ «وام‌ها و تسهیلات» (۵j). هیچ متد نوشتنی ندارد. */
interface LoanPageRepository {
    /** همهٔ وام‌ها و خریدهای اقساطی به ترتیب اصلی `hesabno:loans`. */
    suspend fun getLoans(): List<Loan>

    /** همهٔ اقساط به ترتیب اصلی `hesabno:installments`. */
    suspend fun getInstallments(): List<Installment>
}
