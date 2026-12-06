package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Account

/** مخزن [Account]؛ قرارداد دامنه که لایهٔ داده پیاده می‌کند. */
interface AccountRepository : ListRepository<Account> {
    /** فقط اقلام یک کلید منبع (مثلاً `hesabno:accounts_v5`). */
    suspend fun getBySource(sourceKey: String): List<Account>
}
