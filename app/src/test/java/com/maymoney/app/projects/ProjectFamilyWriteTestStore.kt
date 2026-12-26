package com.maymoney.app.projects

import com.maymoney.app.data.local.dao.CatalogItemDao
import com.maymoney.app.data.local.dao.CatalogMetaDao
import com.maymoney.app.data.local.dao.ProjectFamilyDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.CatalogItemEntity
import com.maymoney.app.data.local.entity.CatalogMetaEntity
import com.maymoney.app.data.mapper.CatalogJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.repository.ProjectFamilyPageRepositoryImpl
import com.maymoney.app.data.repository.ProjectFamilyWriteRepositoryImpl
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.projects.EditProjectFamilyUseCase
import com.maymoney.app.domain.usecase.projects.GetProjectFamilyPageUseCase
import com.maymoney.app.ui.feature.projects.ProjectFamilyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * پایگاه درون‌حافظهٔ `catalog_items`/`catalog_meta` (با همان یکتایی `sourceKey + name` فراداده که Room دارد) و ستون‌های صریح
 * `project`/`familyMember` اسناد، زیر مخزن‌های واقعی [ProjectFamilyPageRepositoryImpl] و [ProjectFamilyWriteRepositoryImpl] و
 * ViewModel واقعی (فاز C، C-7b). دادهٔ آغازین مثل مهاجرت یک‌باره از مقدار خام `localStorage` ([CatalogJsonMapper]) ساخته می‌شود.
 */
class ProjectFamilyWriteTestStore(seed: Map<String, String>, theme: String? = null) {
    val itemRows = mutableListOf<CatalogItemEntity>()
    val metaRows = mutableListOf<CatalogMetaEntity>()
    private val documentRows = mutableListOf<Pair<String?, String?>>()
    var transactions = 0
    var writes = 0

    val items = object : CatalogItemDao {
        override suspend fun insertAll(items: List<CatalogItemEntity>) { writes++; itemRows += items }
        override suspend fun getBySource(sourceKey: String) = itemRows.filter { it.sourceKey == sourceKey }.sortedBy { it.position }
        override suspend fun deleteBySource(sourceKey: String) { writes++; itemRows.removeAll { it.sourceKey == sourceKey } }
        override suspend fun count() = itemRows.size
        override suspend fun deleteAll() { itemRows.clear() }
    }

    val meta = object : CatalogMetaDao {
        override suspend fun insertAll(items: List<CatalogMetaEntity>) {
            writes++
            for (m in items) {
                check(metaRows.none { it.sourceKey == m.sourceKey && it.name == m.name }) { "UNIQUE(sourceKey, name) ${m.name}" }
                metaRows += m
            }
        }
        override suspend fun getBySource(sourceKey: String) = metaRows.filter { it.sourceKey == sourceKey }.sortedBy { it.position }
        override suspend fun deleteBySource(sourceKey: String) { writes++; metaRows.removeAll { it.sourceKey == sourceKey } }
        override suspend fun count() = metaRows.size
        override suspend fun deleteAll() { metaRows.clear() }
    }

    /** همان `ProjectFamilySql`: مقدارهای متمایز ناخالی ستون، مرتب. */
    val documents = object : ProjectFamilyDao {
        override suspend fun documentProjects() = documentRows.mapNotNull { it.first }.filter { it.isNotEmpty() }.distinct().sorted()
        override suspend fun documentFamilyMembers() = documentRows.mapNotNull { it.second }.filter { it.isNotEmpty() }.distinct().sorted()
    }

    val runner = object : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) { transactions++; block() }
    }

    class Stored(theme: String?) : StoredValueRepository {
        val values = mutableMapOf<String, String>().apply { if (theme != null) put("hesabno:theme", theme) }
        var saves = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { saves++ }
    }

    val stored = Stored(theme)

    val pageRepository = ProjectFamilyPageRepositoryImpl(items, meta, documents, Dispatchers.Unconfined)
    val writeRepository = ProjectFamilyWriteRepositoryImpl(items, meta, documents, runner, Dispatchers.Unconfined)
    val edit = EditProjectFamilyUseCase(writeRepository)

    fun viewModel() = ProjectFamilyViewModel(GetProjectFamilyPageUseCase(pageRepository), stored, edit)

    init {
        for ((key, raw) in seed) {
            when (key) {
                in ITEM_KEYS -> runCatching { CatalogJsonMapper.itemsFromJson(raw, key) }.getOrNull()?.forEach { itemRows += it.toEntity() }
                in META_KEYS -> runCatching { CatalogJsonMapper.metaFromJson(raw, key) }.getOrNull()?.forEach { metaRows += it.toEntity() }
                "hesabno:transactions" -> LegacyJson.parseToJsonElement(raw).jsonArray.forEach { t ->
                    val o = t.jsonObject
                    fun s(k: String) = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
                    documentRows += s("project") to s("familyMember")
                }
            }
        }
    }

    /** مقدار JSON هر کلید پس از نوشتن، مثل `localStorage` (کلید بی سطر ⇒ null). */
    fun storage(): Map<String, JsonElement?> {
        val out = LinkedHashMap<String, JsonElement?>()
        for (k in ITEM_KEYS) {
            val rows = itemRows.filter { it.sourceKey == k }
            out[k] = if (rows.isEmpty()) null else LegacyJson.parseToJsonElement(CatalogJsonMapper.itemsToJson(rows.map { it.toDomain() }))
        }
        for (k in META_KEYS) {
            val rows = metaRows.filter { it.sourceKey == k }
            out[k] = if (rows.isEmpty()) null else LegacyJson.parseToJsonElement(CatalogJsonMapper.metaToJson(rows.map { it.toDomain() }))
        }
        return out
    }

    companion object {
        val ITEM_KEYS = listOf("hesabno:projects", "hesabno:familyMembers", "hesabno:family_members")
        val META_KEYS = listOf("hesabno:projectMeta", "hesabno:familyMemberMeta")

        /** کلید بی مقدار و آرایه/شیء خالی یکی گرفته می‌شوند (Room برای `[]`/`{}` سطری ندارد). */
        fun normalize(key: String, value: JsonElement?): JsonElement = when {
            value == null || value is kotlinx.serialization.json.JsonNull -> if (key in META_KEYS) JsonObject(emptyMap()) else JsonArray(emptyList())
            else -> value
        }
    }
}
