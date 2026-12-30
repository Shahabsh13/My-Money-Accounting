package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.NotificationEntry
import com.maymoney.app.domain.repository.NotificationCenterRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * صندوق اعلان‌ها در `stored_values` با کلید و قالب WebView (`hesabno:notification-center:v1`، 000b): آرایهٔ اشیاء
 * `{nativeId, nativeIds, id, key, title, body, target, createdAt, read}`. خواندن مثل `list()` فقط اقلام `valid` را نگه می‌دارد
 * (JSON خراب ⇒ فهرست خالی)؛ نوشتن همان آرایه را می‌نویسد (پس اقلام نامعتبر مثل `save(list().map(…))` WebView کنار می‌روند).
 */
class NotificationCenterRepositoryImpl(
    private val dao: StoredValueDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : NotificationCenterRepository {
    override suspend fun list(): List<NotificationEntry> = withContext(io) { parse(dao.get(KEY)?.rawValue) }

    override suspend fun save(entries: List<NotificationEntry>) = withContext(io) { dao.upsert(StoredValueEntity(KEY, write(entries))) }

    companion object {
        const val KEY = "hesabno:notification-center:v1"

        private fun str(o: JsonObject, k: String): String? = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content

        fun parse(raw: String?): List<NotificationEntry> {
            val array = runCatching { LegacyJson.parseToJsonElement(raw ?: "[]") as? JsonArray }.getOrNull() ?: return emptyList()
            return array.mapNotNull { e ->
                val o = e as? JsonObject ?: return@mapNotNull null
                val id = str(o, "id") ?: return@mapNotNull null
                val key = str(o, "key") ?: return@mapNotNull null
                val title = str(o, "title") ?: return@mapNotNull null
                val body = str(o, "body") ?: return@mapNotNull null
                val target = str(o, "target") ?: return@mapNotNull null
                val at = (o["createdAt"] as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull?.takeIf { it.isFinite() } ?: return@mapNotNull null
                val read = (o["read"] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull ?: return@mapNotNull null
                val ids = (o["nativeIds"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }.orEmpty()
                NotificationEntry(str(o, "nativeId"), ids, id, key, title, body, target, at.toLong(), read)
            }
        }

        fun write(entries: List<NotificationEntry>): String = JsonArray(
            entries.map { n ->
                JsonObject(
                    linkedMapOf(
                        "nativeId" to (n.nativeId?.let(::JsonPrimitive) ?: JsonNull),
                        "nativeIds" to JsonArray(n.nativeIds.map(::JsonPrimitive)),
                        "id" to JsonPrimitive(n.id),
                        "key" to JsonPrimitive(n.key),
                        "title" to JsonPrimitive(n.title),
                        "body" to JsonPrimitive(n.body),
                        "target" to JsonPrimitive(n.target),
                        "createdAt" to JsonPrimitive(n.createdAt),
                        "read" to JsonPrimitive(n.read),
                    ),
                )
            },
        ).toString()
    }
}
