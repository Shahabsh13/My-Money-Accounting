package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.RefundSavePlan
import com.maymoney.app.domain.model.Transaction

/**
 * نوشتن سند اصلاحی و رسید برگشت وجه (فاز C برش C-2) فقط در پایگاه دادهٔ Native، هر کدام در یک تراکنش.
 */
interface CorrectionWriteRepository {
    /**
     * سند اصلاحی (`Y` = `onUpdate` در `App`): سند تازه ([replacePosition] null) در **ابتدای** آرایه (`[L, ...se]`) یا جایگزینی سند
     * موجود در [replacePosition]؛ ردیف‌های مرکب نوشته می‌شوند؛ سپس `reversedByDocNumber` اسناد [targetPositions] (ترتیب پیش از درج)
     * = [reversedBy]. سند نهایی با ترتیبش را برمی‌گرداند.
     */
    suspend fun saveCorrection(correction: Transaction, replacePosition: Int?, targetPositions: List<Int>, reversedBy: LegacyId?): Transaction

    /** رسید برگشت وجه (تازه به انتهای آرایه یا ویرایش در جای خود)، سرفصل «برگشت وجه» تازه و تغییر سند اصلی. */
    suspend fun saveRefund(plan: RefundSavePlan): Transaction
}
