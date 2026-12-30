package com.maymoney.app.data.local.dao

import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.entity.LoanEntity

/**
 * B156: [LoanDao] با پیوند خودکار نام سرفصل ⇒ شناسه (همان قاعدهٔ اسناد، [AccountLinker.relinkSideTables]). همهٔ نوشتن‌کننده‌ها از همین در
 * می‌گذرند، پس هیچ‌کدام لازم نیست شناسه‌ها را بدانند:
 *
 * - درج ⇒ پیوند از نام‌ها؛ درج پس از `deleteAll` در همان نمونه (بازنویسی کامل جدول) شناسه‌های قبلی سطر هم‌شناسه (`jsId`) را برمی‌گرداند
 *   تا پیوند ثبت‌شده با سرفصل هم‌نامی که بعداً اضافه شده گم نشود؛
 * - به‌روزرسانی ⇒ شناسه‌های قبلی همان سطر نگه داشته و دوباره سنجیده می‌شوند (اگر نام همان فیلد عوض شده، از نام تازه).
 *
 * شناسهٔ نگه‌داشته فقط وقتی می‌ماند که سرفصلش هنوز همان نام را دارد (قاعدهٔ `AccountLinkResolver`).
 */
class LinkingLoanDao(
    private val delegate: LoanDao,
    private val linker: AccountLinker,
) : LoanDao by delegate {
    private var previous: Map<String?, LoanEntity> = emptyMap()

    private fun LoanEntity.keep(old: LoanEntity?): LoanEntity = if (old == null) this else copy(destinationAccountId = old.destinationAccountId, downPaymentAccountId = old.downPaymentAccountId, lotteryReceivedAccountId = old.lotteryReceivedAccountId, upfrontFeeAccountId = old.upfrontFeeAccountId)

    override suspend fun deleteAll() {
        previous = delegate.getAll().associateBy { it.jsId }
        delegate.deleteAll()
    }

    override suspend fun insertAll(items: List<LoanEntity>) {
        delegate.insertAll(items.map { item -> item.keep(item.jsId?.let { previous[it] }) })
        previous = emptyMap()
        linker.relinkSideTables()
    }
}
