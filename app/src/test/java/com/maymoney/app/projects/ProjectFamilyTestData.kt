package com.maymoney.app.projects

import com.maymoney.app.data.mapper.CatalogJsonMapper
import com.maymoney.app.data.mapper.ProjectFamilyPageMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.ProjectFamilyEntry
import com.maymoney.app.domain.model.ProjectFamilyMetaRecord
import com.maymoney.app.domain.model.ProjectFamilyPageSource
import com.maymoney.app.domain.repository.ProjectFamilyPageRepository
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * دادهٔ مرجع بند ۴ (`projects/projects-family-reference.json`، 077 + 087 در Chromium ۳۹۳×۸۷۳) و منبع/مخزن جعلی فقط-خواندنی.
 * مقدار هر کلید مثل مهاجرت یک‌باره خوانده می‌شود: آرایه ⇒ سطرهای `catalog_items`؛ JSON نامعتبر یا غیرآرایه ⇒ هیچ سطری
 * (مهاجر آن را خام در `stored_values` نگه می‌دارد).
 */
object ProjectFamilyTestData {
    val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            ProjectFamilyTestData::class.java.getResourceAsStream("/projects/projects-family-reference.json")!!
                .bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    fun scenario(name: String): JsonObject = fixture["scenarios"]!!.jsonObject[name]!!.jsonObject

    private fun raw(seed: JsonObject, key: String): String? =
        seed[key]?.let { if (it is JsonPrimitive && it.isString) it.content else it.toString() }

    private fun entries(seed: JsonObject, key: String): List<ProjectFamilyEntry> =
        raw(seed, key)?.let { runCatching { CatalogJsonMapper.itemsFromJson(it, key) }.getOrNull() }.orEmpty()
            .map { ProjectFamilyPageMapper.entry(it.toEntity()) }

    private fun meta(seed: JsonObject, key: String): List<ProjectFamilyMetaRecord> =
        raw(seed, key)?.let { runCatching { CatalogJsonMapper.metaFromJson(it, key) }.getOrNull() }.orEmpty()
            .map { ProjectFamilyPageMapper.meta(it.toEntity()) }

    /** همان خروجی `ProjectFamilySql` (مقدار متمایز ناخالی رشته‌ای ستون). */
    private fun documentNames(seed: JsonObject, field: String): List<String> =
        seed["hesabno:transactions"]?.jsonArray.orEmpty()
            .mapNotNull { (it.jsonObject[field] as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }
            .filter { it.isNotEmpty() }.distinct().sorted()

    fun source(name: String): ProjectFamilyPageSource {
        val seed = scenario(name)["seed"]!!.jsonObject
        return ProjectFamilyPageSource(
            projects = entries(seed, "hesabno:projects"),
            familyMembers = entries(seed, "hesabno:familyMembers"),
            legacyFamilyMembers = entries(seed, "hesabno:family_members"),
            projectMeta = meta(seed, "hesabno:projectMeta"),
            familyMemberMeta = meta(seed, "hesabno:familyMemberMeta"),
            documentProjects = documentNames(seed, "project"),
            documentFamilyMembers = documentNames(seed, "familyMember"),
        )
    }

    /** مخزن جعلی که هر خواندن را می‌شمارد و هیچ متد نوشتنی ندارد. */
    class Repo(private val source: ProjectFamilyPageSource) : ProjectFamilyPageRepository {
        var reads = 0
        override suspend fun getProjects() = source.projects.also { reads++ }
        override suspend fun getFamilyMembers() = source.familyMembers.also { reads++ }
        override suspend fun getLegacyFamilyMembers() = source.legacyFamilyMembers.also { reads++ }
        override suspend fun getProjectMeta() = source.projectMeta.also { reads++ }
        override suspend fun getFamilyMemberMeta() = source.familyMemberMeta.also { reads++ }
        override suspend fun getDocumentProjects() = source.documentProjects.also { reads++ }
        override suspend fun getDocumentFamilyMembers() = source.documentFamilyMembers.also { reads++ }
    }
}
