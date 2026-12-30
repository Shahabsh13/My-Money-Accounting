package com.maymoney.app.data.local.dao

import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.entity.FiscalYearEntity

/**
 * B156: [FiscalYearDao] با پیوند خودکار اسناد بایگانی سال‌های بسته به سرفصل با شناسه ([AccountLinker.relinkArchives]). جدول همیشه کامل
 * بازنویسی می‌شود (`deleteAll` + `insertAll`)؛ سطری که همان `jsId` و همان JSON اسناد بایگانی را دارد ستون شناسه‌های قبلی را نگه می‌دارد
 * (مگر نوشتن‌کننده خودش شناسه‌ها را داده باشد، مثل بستن سال از سطرهای زنده)، سپس همه دوباره سنجیده می‌شوند.
 */
class LinkingFiscalYearDao(
    private val delegate: FiscalYearDao,
    private val linker: AccountLinker,
) : FiscalYearDao by delegate {
    private var previous: Map<String?, FiscalYearEntity> = emptyMap()

    override suspend fun deleteAll() {
        previous = delegate.getAll().associateBy { it.jsId }
        delegate.deleteAll()
    }

    override suspend fun insertAll(items: List<FiscalYearEntity>) {
        delegate.insertAll(
            items.map { item ->
                val old = item.jsId?.let { previous[it] }
                if (item.archivedAccountLinksJson == null && old != null && old.archivedTransactionsJson == item.archivedTransactionsJson) {
                    item.copy(archivedAccountLinksJson = old.archivedAccountLinksJson)
                } else {
                    item
                }
            },
        )
        previous = emptyMap()
        linker.relinkArchives()
    }
}
