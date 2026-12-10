package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.InstallmentEntity
import com.maymoney.app.data.local.entity.LoanEntity
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.Loan

/**
 * نگاشت سطرهای `loans`/`installments` به مدل دامنهٔ صفحهٔ وام‌ها (۵j). همان نگاشت بی‌اتلاف مرحلهٔ ۲ است؛ این
 * شیء فقط نقطهٔ ورود فقط-خواندنی صفحه را جدا می‌کند تا [com.maymoney.app.data.repository.LoanPageRepositoryImpl]
 * به نگاشت معکوس (`toEntity`) دسترسی نداشته باشد.
 */
object LoanPageMapper {
    fun loan(entity: LoanEntity): Loan = entity.toDomain()

    fun installment(entity: InstallmentEntity): Installment = entity.toDomain()
}
