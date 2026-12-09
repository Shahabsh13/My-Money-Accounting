package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.ChequeRecord
import com.maymoney.app.domain.model.ChequeReplacementPayment

/** خواندن فقط-خواندنی دادهٔ صفحهٔ «مدیریت چک‌ها»؛ پیاده‌سازی در لایهٔ داده. */
interface ChequePageRepository {
    /** همهٔ اسناد دارای شیء `check` (هر روشی)، به ترتیب اصلی. */
    suspend fun getChequeRecords(): List<ChequeRecord>

    /** اسناد با `isCheckReplacementPayment === true`، به ترتیب اصلی. */
    suspend fun getReplacementPayments(): List<ChequeReplacementPayment>
}
