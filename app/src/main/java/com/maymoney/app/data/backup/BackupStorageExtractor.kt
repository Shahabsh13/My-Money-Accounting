package com.maymoney.app.data.backup

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.usecase.backup.BackupStorageKeys
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * خواندن بی‌اتلاف دادهٔ ذخیره‌ای پشتیبان‌های WebView (قانون ۳ GUIDE): قالب 5.1 با `storageData` ۲۴ یا ۲۳ کلیدی (دستی `vq`،
 * پیش از ریست 108، گوگل درایو)، پشتیبان خودکار/چرخشی با `entries` (000a)، فایل 5.1 بی‌`storageData` (فقط آرایه‌ها) و
 * `entries` پشتیبان رمزگذاری‌شدهٔ 203 پس از رمزگشایی. خروجی همان رشته‌های خام است تا `LegacySnapshotParser` بخواند؛ هیچ
 * چیزی نوشته نمی‌شود.
 */
object BackupStorageExtractor {
    /** null یعنی متن، شیء JSON پشتیبان نیست. */
    fun extract(text: String): BackupStorageSnapshot? {
        val root = runCatching { LegacyJson.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return null
        val currency = (root["currency"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        val storage = root["storageData"] as? JsonObject
        val entries = root["entries"] as? JsonObject
        val restoredFields = BackupStorageKeys.ARRAY_FIELD_KEYS.map { it.first }.toSet()
        return when {
            storage != null -> {
                val values = LinkedHashMap<String, String>()
                val deletes = ArrayList<String>()
                val invalid = ArrayList<String>()
                storage.forEach { (key, value) ->
                    when {
                        value is JsonNull -> deletes += key
                        value is JsonPrimitive && value.isString -> values[key] = value.content
                        else -> invalid += key
                    }
                }
                BackupStorageSnapshot(BackupStorageSnapshot.Source.STORAGE_DATA, values, deletes, emptyList(), invalid, currency)
            }
            entries != null -> {
                val values = LinkedHashMap<String, String>()
                val invalid = ArrayList<String>()
                entries.forEach { (key, value) ->
                    if (value is JsonPrimitive && value.isString) values[key] = value.content else invalid += key
                }
                BackupStorageSnapshot(BackupStorageSnapshot.Source.ENTRIES, values, emptyList(), emptyList(), invalid, currency)
            }
            else -> {
                val values = LinkedHashMap<String, String>()
                for ((field, key) in BackupStorageKeys.ARRAY_FIELD_KEYS) {
                    val value = root[field] as? JsonArray ?: continue
                    values[key] = value.toString()
                }
                val notRestored = listOf("projects", "familyMembers").filter { root.containsKey(it) && it !in restoredFields }
                BackupStorageSnapshot(BackupStorageSnapshot.Source.ARRAYS, values, emptyList(), notRestored, emptyList(), currency)
            }
        }
    }

    /** `entries` رمزگشایی‌شدهٔ 203 به همان ترتیب. */
    fun fromEncryptedEntries(entries: List<Pair<String, String>>): BackupStorageSnapshot =
        BackupStorageSnapshot(
            BackupStorageSnapshot.Source.ENCRYPTED_ENTRIES,
            LinkedHashMap<String, String>().apply { entries.forEach { (k, v) -> put(k, v) } },
            emptyList(), emptyList(), emptyList(), null,
        )
}
