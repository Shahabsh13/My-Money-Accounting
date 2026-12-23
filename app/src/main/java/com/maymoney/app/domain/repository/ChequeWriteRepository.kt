package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.ChequeWriteItem
import com.maymoney.app.domain.model.ChequeWritePlan

/**
 * نوشتن کنش‌های «مدیریت چک‌ها» (فاز C، برش C-4) فقط در پایگاه دادهٔ پیش‌نمایش Native (`maymoney_native.db`)؛ هرگز `kv_store`.
 */
interface ChequeWriteRepository {
    /**
     * اسناد لازم کنش‌های چک به ترتیب اصلی: اسناد دارای `check` و نامزدهای ارجاع 201 (هر سندی که `reversalOfDocNumber`،
     * `reversedByDocNumber` یا کلید اضافه دارد)؛ هرگز کل جدول و ردیف‌های سند مرکب لازم نیستند.
     */
    suspend fun load(): List<ChequeWriteItem>

    /** جفت‌های (`id`، `documentNumber`) متنی همهٔ اسناد برای شمارهٔ سند تازه (اسکریپت 134). */
    suspend fun documentKeys(): List<Pair<String?, String?>>

    /** سند چک [ChequeWritePlan.position] را بازنویسی و (اگر هست) پرداخت جایگزین را به انتها می‌افزاید؛ همه در یک تراکنش. */
    suspend fun apply(plan: ChequeWritePlan)
}
