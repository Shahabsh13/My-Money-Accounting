package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.LoanWritePlan
import com.maymoney.app.domain.model.LoanWriteSnapshot

/**
 * نوشتن کنش‌های صفحهٔ وام‌ها (فاز C، برش C-5) فقط در پایگاه پیش‌نمایش Native (`loans`، `installments`، `transactions`)؛ هرگز
 * `kv_store`. [apply] همهٔ تغییرهای یک کنش را در یک تراکنش پایگاه داده می‌نویسد.
 */
interface LoanWriteRepository {
    suspend fun load(): LoanWriteSnapshot

    suspend fun apply(plan: LoanWritePlan)
}
