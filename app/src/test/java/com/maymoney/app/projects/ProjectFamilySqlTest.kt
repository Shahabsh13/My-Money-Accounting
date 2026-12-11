package com.maymoney.app.projects

import com.maymoney.app.data.local.dao.CatalogItemDao
import com.maymoney.app.data.local.dao.CatalogMetaDao
import com.maymoney.app.data.local.dao.ProjectFamilyDao
import com.maymoney.app.data.local.entity.CatalogItemEntity
import com.maymoney.app.data.local.entity.CatalogMetaEntity
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.query.ProjectFamilySql
import com.maymoney.app.data.mapper.CatalogJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.repository.ProjectFamilyPageRepositoryImpl
import com.maymoney.app.domain.model.ProjectFamilyTab
import com.maymoney.app.domain.usecase.projects.GetProjectFamilyPageUseCase
import com.maymoney.app.domain.usecase.projects.ProjectFamilyPageRules
import java.io.File
import java.lang.reflect.Modifier
import java.sql.Connection
import java.sql.DriverManager
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * متن واقعی [ProjectFamilySql] روی SQLite (sqlite-jdbc) با جدول `transactions` ساخته‌شده از شِمای exportشدهٔ Room، و
 * [ProjectFamilyPageRepositoryImpl] روی آن با DAOهای جعلی فهرست/فراداده: همان نمای مرجع دادهٔ نمونه (`seed`)، فقط با
 * خواندن و بدون هیچ نوشتن.
 */
class ProjectFamilySqlTest {
    private class JdbcProjectFamilyDao(transactions: List<TransactionEntity>) : ProjectFamilyDao {
        private val connection: Connection = DriverManager.getConnection("jdbc:sqlite::memory:")

        init {
            val schema = listOf("schemas", "app/schemas")
                .map { File(it, "com.maymoney.app.data.local.db.AppDatabase/1.json") }.first { it.exists() }.readText()
            val entities = LegacyJson.parseToJsonElement(schema).jsonObject["database"]!!.jsonObject["entities"]!!.jsonArray
            connection.createStatement().use { st ->
                for (entity in entities) {
                    val o = entity.jsonObject
                    val table = o["tableName"]!!.jsonPrimitive.content
                    if (table != "transactions") continue
                    st.execute(o["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                }
            }
            transactions.forEachIndexed { i, t -> insert(t.copy(rowId = i + 1L)) }
        }

        private fun insert(row: TransactionEntity) {
            val fs = row.javaClass.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }
            val sql = "INSERT INTO transactions (${fs.joinToString { "`${it.name}`" }}) VALUES (${fs.joinToString { "?" }})"
            connection.prepareStatement(sql).use { ps ->
                fs.forEachIndexed { i, f -> ps.setObject(i + 1, f.get(row)) }
                ps.executeUpdate()
            }
        }

        private fun names(sql: String): List<String> = connection.createStatement().use { st ->
            st.executeQuery(sql).use { rs -> buildList { while (rs.next()) add(rs.getString(1)) } }
        }

        override suspend fun documentProjects(): List<String> = names(ProjectFamilySql.DOCUMENT_PROJECTS)
        override suspend fun documentFamilyMembers(): List<String> = names(ProjectFamilySql.DOCUMENT_FAMILY_MEMBERS)
    }

    private class Items(private val rows: List<CatalogItemEntity>) : CatalogItemDao {
        override suspend fun insertAll(items: List<CatalogItemEntity>) { error("read-only") }
        override suspend fun getBySource(sourceKey: String) = rows.filter { it.sourceKey == sourceKey }.sortedBy { it.position }
        override suspend fun deleteBySource(sourceKey: String) { error("read-only") }
        override suspend fun count() = rows.size
        override suspend fun deleteAll() { error("read-only") }
    }

    private class Meta(private val rows: List<CatalogMetaEntity>) : CatalogMetaDao {
        override suspend fun insertAll(items: List<CatalogMetaEntity>) { error("read-only") }
        override suspend fun getBySource(sourceKey: String) = rows.filter { it.sourceKey == sourceKey }.sortedBy { it.position }
        override suspend fun deleteBySource(sourceKey: String) { error("read-only") }
        override suspend fun count() = rows.size
        override suspend fun deleteAll() { error("read-only") }
    }

    @Test
    fun sqlReturnsDistinctNonEmptyNamesAndRepositoryMatchesReference() = runBlocking {
        val seed = ProjectFamilyTestData.scenario("seed")["seed"]!!.jsonObject
        val docs = seed["hesabno:transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i).toEntity() }
        val extra = listOf(
            docs[0].copy(project = "سفر شمال", familyMember = null), // تکراری
            docs[0].copy(project = "", familyMember = ""), // خالی
        )
        val dao = JdbcProjectFamilyDao(docs + extra)
        assertEquals(listOf("  شرکت   آریا ", "home office", "سفر شمال"), dao.documentProjects())
        assertEquals(listOf(" همسر ", "علی"), dao.documentFamilyMembers())

        fun items(key: String) = CatalogJsonMapper.itemsFromJson(seed[key]!!.toString(), key).map { it.toEntity() }
        fun meta(key: String) = CatalogJsonMapper.metaFromJson(seed[key]!!.toString(), key).map { it.toEntity() }
        val repo = ProjectFamilyPageRepositoryImpl(
            Items(items("hesabno:projects") + items("hesabno:familyMembers") + items("hesabno:family_members")),
            Meta(meta("hesabno:projectMeta") + meta("hesabno:familyMemberMeta")),
            dao,
        )
        val source = GetProjectFamilyPageUseCase(repo)()
        for (tab in ProjectFamilyTab.values()) {
            assertEquals(ProjectFamilyPageRules.view(ProjectFamilyTestData.source("seed"), tab), ProjectFamilyPageRules.view(source, tab))
        }
        assertTrue(ProjectFamilyPageRules.view(source, ProjectFamilyTab.PROJECTS).rows[1].used)
    }
}
