package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.LedgerBalanceAggregates
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LedgerSplitAggregates

/**
 * دسترسی تجمیعی دفترکل: مانده‌ها و جمع‌ها با `SUM`/`GROUP BY` در خود SQL ساخته می‌شوند و هیچ متدی کل
 * اسناد را در حافظه لود نمی‌کند. پیاده‌سازی باید روی Dispatcher پس‌زمینه اجرا شود.
 */
interface LedgerRepository {
    /** سطل‌های امضای اسناد برای محاسبهٔ مانده‌ی همهٔ حساب‌ها. */
    suspend fun balanceAggregates(): LedgerBalanceAggregates

    /** سطل‌های تفکیک درآمد/هزینه با تاریخ؛ با [fromDate]/[toDate] غیر null فقط اسناد آن بازه (مقایسهٔ رشته‌ای). */
    suspend fun splitAggregates(fromDate: String?, toDate: String?): LedgerSplitAggregates

    /** همهٔ نام‌های خام متمایزی که اسناد به آن‌ها اشاره می‌کنند (حساب، طرف، مقصد، کارمزد، بانک چک، ردیف‌ها). */
    suspend fun referencedNames(): List<String>

    /**
     * اسنادی که ممکن است حسابی با نام‌های خام [rawNames] را لمس کنند، به ترتیب اصلی و با ردیف‌ها؛ به‌علاوهٔ
     * همهٔ سندهای چکی اگر [includeCheckDocuments]، همهٔ سندهای با کارمزد مثبت اگر [includePositiveFeeDocuments]
     * و همیشه سندهای مرکب نامنظم.
     */
    suspend fun documentsReferencing(
        rawNames: Collection<String>,
        includeCheckDocuments: Boolean,
        includePositiveFeeDocuments: Boolean,
    ): List<LedgerDocument>

    /** دستهٔ سند اصلی برگشت وجه: اولین سند هزینهٔ غیربرگشتی که `documentNumber ?? id` آن برابر [documentNumber] است. */
    suspend fun refundSourceCategory(documentNumber: String): String?
}
