package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.CatalogItem
import com.maymoney.app.domain.model.CatalogMeta

/** مخزن فهرست پروژه‌ها/اعضای خانواده و فرادادهٔ آن‌ها، به تفکیک کلید منبع. */
interface CatalogRepository {
    /** اقلام یک فهرست (مثلاً `hesabno:projects`) به ترتیب اصلی. */
    suspend fun getItems(sourceKey: String): List<CatalogItem>

    /** جایگزینی اتمی اقلام یک فهرست. */
    suspend fun replaceItems(sourceKey: String, items: List<CatalogItem>)

    /** فرادادهٔ یک کلید متا (مثلاً `hesabno:projectMeta`). */
    suspend fun getMeta(sourceKey: String): List<CatalogMeta>

    /** جایگزینی اتمی فرادادهٔ یک کلید متا. */
    suspend fun replaceMeta(sourceKey: String, meta: List<CatalogMeta>)
}
