package com.maymoney.app.data.local.dao

import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.entity.BudgetEntity

/**
 * B156: [BudgetDao] با پیوند خودکار نام سرفصل ⇒ شناسه (همان قاعدهٔ اسناد، [AccountLinker.relinkSideTables]). همهٔ نوشتن‌کننده‌ها از همین در
 * می‌گذرند، پس هیچ‌کدام لازم نیست شناسه‌ها را بدانند:
 *
 * - درج ⇒ پیوند از نام‌ها؛ درج پس از `deleteAll` در همان نمونه (بازنویسی کامل جدول) شناسه‌های قبلی سطر هم‌شناسه (`jsId`) را برمی‌گرداند
 *   تا پیوند ثبت‌شده با سرفصل هم‌نامی که بعداً اضافه شده گم نشود؛
 * - به‌روزرسانی ⇒ شناسه‌های قبلی همان سطر نگه داشته و دوباره سنجیده می‌شوند (اگر نام همان فیلد عوض شده، از نام تازه).
 *
 * شناسهٔ نگه‌داشته فقط وقتی می‌ماند که سرفصلش هنوز همان نام را دارد (قاعدهٔ `AccountLinkResolver`).
 */
class LinkingBudgetDao(
    private val delegate: BudgetDao,
    private val linker: AccountLinker,
) : BudgetDao by delegate {
    private var previous: Map<String?, BudgetEntity> = emptyMap()

    private fun BudgetEntity.keep(old: BudgetEntity?): BudgetEntity = if (old == null) this else copy(categoryId = old.categoryId)

    override suspend fun deleteAll() {
        previous = delegate.getAll().associateBy { it.jsId }
        delegate.deleteAll()
    }

    override suspend fun insertAll(items: List<BudgetEntity>) {
        delegate.insertAll(items.map { item -> item.keep(item.jsId?.let { previous[it] }) })
        previous = emptyMap()
        linker.relinkSideTables()
    }

    override suspend fun insert(item: BudgetEntity) {
        delegate.insert(item)
        linker.relinkSideTables()
    }

    override suspend fun update(item: BudgetEntity) {
        delegate.update(item.keep(delegate.getAll().firstOrNull { it.rowId == item.rowId }))
        linker.relinkSideTables()
    }
}
