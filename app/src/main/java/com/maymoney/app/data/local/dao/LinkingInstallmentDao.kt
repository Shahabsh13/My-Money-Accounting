package com.maymoney.app.data.local.dao

import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.entity.InstallmentEntity

/**
 * B156: [InstallmentDao] با پیوند خودکار نام سرفصل ⇒ شناسه (همان قاعدهٔ اسناد، [AccountLinker.relinkSideTables]). همهٔ نوشتن‌کننده‌ها از همین در
 * می‌گذرند، پس هیچ‌کدام لازم نیست شناسه‌ها را بدانند:
 *
 * - درج ⇒ پیوند از نام‌ها؛ درج پس از `deleteAll` در همان نمونه (بازنویسی کامل جدول) شناسه‌های قبلی سطر هم‌شناسه (`jsId`) را برمی‌گرداند
 *   تا پیوند ثبت‌شده با سرفصل هم‌نامی که بعداً اضافه شده گم نشود؛
 * - به‌روزرسانی ⇒ شناسه‌های قبلی همان سطر نگه داشته و دوباره سنجیده می‌شوند (اگر نام همان فیلد عوض شده، از نام تازه).
 *
 * شناسهٔ نگه‌داشته فقط وقتی می‌ماند که سرفصلش هنوز همان نام را دارد (قاعدهٔ `AccountLinkResolver`).
 */
class LinkingInstallmentDao(
    private val delegate: InstallmentDao,
    private val linker: AccountLinker,
) : InstallmentDao by delegate {
    private var previous: Map<String?, InstallmentEntity> = emptyMap()

    private fun InstallmentEntity.keep(old: InstallmentEntity?): InstallmentEntity = if (old == null) this else copy(paidFromAccountId = old.paidFromAccountId)

    override suspend fun deleteAll() {
        previous = delegate.getAll().associateBy { it.jsId }
        delegate.deleteAll()
    }

    override suspend fun insertAll(items: List<InstallmentEntity>) {
        delegate.insertAll(items.map { item -> item.keep(item.jsId?.let { previous[it] }) })
        previous = emptyMap()
        linker.relinkSideTables()
    }
}
