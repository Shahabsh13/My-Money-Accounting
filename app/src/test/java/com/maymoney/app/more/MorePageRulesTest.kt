package com.maymoney.app.more

import com.maymoney.app.data.mapper.UserProfileJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.UserProfileRepository
import com.maymoney.app.domain.usecase.more.GetMorePageUseCase
import com.maymoney.app.domain.usecase.more.MorePageRules
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * صفحهٔ «بیشتر» (۵g) در برابر WebView واقعی: `more-page-reference.json` (هشت پروفایل/پشتیبان، متن دیدنی کارت
 * پروفایل، رنگ گرادیان آواتار، سرتیترها و گزینه‌ها و نسخه در Chromium ۳۹۳×۸۷۳).
 */
class MorePageRulesTest {
    private val variants: List<JsonObject> by lazy {
        val text = javaClass.getResourceAsStream("/more/more-page-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject["variants"]!!.jsonArray.map { it.jsonObject }
    }

    /** رنگ‌های گرادیان `bg-gradient-to-tr` هر کلید (اندازه‌گیری‌شده در همان مرجع). */
    private val gradients = mapOf(
        "emerald" to listOf("#009966", "#00BBA7"),
        "violet" to listOf("#7F22FE", "#AD46FF"),
        "rose" to listOf("#EC003F", "#F6339A"),
        "sky" to listOf("#0084D1", "#2B7FFF"),
        "amber" to listOf("#E17100", "#F0B100"),
        "indigo" to listOf("#4F39F6", "#00B8DB"),
    )

    private fun JsonObject.str(key: String): String? = this[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content

    private fun profileOf(variant: JsonObject): UserProfile? =
        variant["input"]!!.jsonObject["user_profile"]?.takeUnless { it is JsonNull }?.let { UserProfileJsonMapper.fromJson(it.jsonObject) }

    @Test
    fun matchesTheWebViewReference() {
        assertEquals(8, variants.size)
        for (variant in variants) {
            val name = variant.str("variant")
            val expected = variant["expected"]!!.jsonObject
            val view = MorePageRules.view(profileOf(variant), variant["input"]!!.jsonObject.str("last_backup_date"), null)
            assertEquals(name, expected.str("name"), view.profile.name)
            assertEquals(name, expected.str("subtitle"), view.profile.subtitle)
            assertEquals(name, expected.str("avatar"), view.profile.avatarEmoji)
            assertEquals(name, expected["avatarGradient"]!!.jsonArray.map { it.jsonPrimitive.content }, gradients.getValue(view.profile.avatarColor))
            val rows = expected["rows"]!!.jsonArray.map { it.jsonObject }
            val actual = view.sections.flatMap { section ->
                listOf(listOf(section.heading)) + section.items.map { listOf(it.title, it.description) }
            }
            // B166: مرجع WebView متن «… پارمیس …» ردیف پشتیبان را دارد (همین‌جا سنجیده می‌شود) و Native متن B166 را؛ بقیهٔ متن‌ها برابر.
            val wanted = rows.map { row ->
                row.str("heading")?.let { listOf(it) } ?: listOf(
                    row.str("title")!!,
                    row.str("description")!!.let { d -> if (d == MorePageRules.WEBVIEW_BACKUP_DESCRIPTION) MorePageRules.BACKUP_DESCRIPTION else d },
                )
            }
            if (expected.str("lastBackup").isNullOrEmpty() && variant["input"]!!.jsonObject.str("last_backup_date").isNullOrEmpty()) {
                assertEquals(name, true, rows.any { it.str("description") == MorePageRules.WEBVIEW_BACKUP_DESCRIPTION })
            }
            assertEquals(name, wanted, actual)
            assertEquals(name, "My Money · نسخه ۱.۰.۲", expected.str("version"))
            assertEquals(name, "1.0.2", view.version)
        }
    }

    @Test
    fun sectionsFollowScript078() {
        val sections = MorePageRules.sections(null)
        assertEquals(listOf("مدیریت مالی", "ابزارهای کاربردی", "تنظیمات", "دوره مالی و پشتیبان‌گیری"), sections.map { it.heading })
        assertEquals(
            listOf(
                listOf("accounts", "checks", "loans", "budgeting"),
                listOf("payambank", "recurring", "projects"),
                listOf("baseSettings", "permissions"),
                listOf("fiscalYear", "exportedFiles", "backup"),
            ),
            sections.map { s -> s.items.map { it.id } },
        )
        assertEquals("آخرین پشتیبان: 1405/09/10", MorePageRules.backupDescription("1405/09/10"))
        // B166: بی تاریخ پشتیبان، متن Native بی «پارمیس» (WebView: «تهیه فایل پشتیبان، پارمیس و ریست داده‌ها»).
        assertEquals("تهیه فایل پشتیبان JSON و اکسل و ریست داده‌ها", MorePageRules.backupDescription(""))
        assertEquals("تهیه فایل پشتیبان، پارمیس و ریست داده‌ها", MorePageRules.WEBVIEW_BACKUP_DESCRIPTION)
    }

    @Test
    fun profileEdgeCases() {
        val base = UserProfileJsonMapper.fromJson(JsonObject(emptyMap()))
        // نسخه: مقدار trim‌شدهٔ میزبان، خالی ⇒ «1.0.2».
        assertEquals("2.3.4", MorePageRules.version(" 2.3.4 "))
        assertEquals("1.0.2", MorePageRules.version("  "))
        // 078 فقط متن دقیق (پس از جمع کردن فاصله‌ها) را عوض می‌کند؛ ارقام لاتین همان «همراه: …» می‌ماند.
        assertEquals("همراه: 09123456789", MorePageRules.profileCard(base.copy(mobile = "09123456789")).subtitle)
        assertEquals("پروفایل شخصی", MorePageRules.profileCard(base.copy(mobile = "\u00A0۰۹۱۲۳۴۵۶۷۸۹")).subtitle)
        // کسب‌وکار با نام خالی ⇒ همراه؛ نام کسب‌وکار در حساب شخصی دیده نمی‌شود.
        assertEquals("همراه: 1", MorePageRules.profileCard(base.copy(accountType = "business", businessName = "", mobile = "1")).subtitle)
        assertEquals(MorePageRules.DEFAULT_SUBTITLE, MorePageRules.profileCard(base.copy(businessName = "x")).subtitle)
        assertEquals("emerald", MorePageRules.profileCard(base.copy(avatarColor = "Violet")).avatarColor)
        assertEquals(MorePageRules.DEFAULT_NAME, MorePageRules.profileCard(null).name)
    }

    @Test
    fun avatarColoursUseTheNineColourProfileTable() {
        val base = UserProfileJsonMapper.fromJson(JsonObject(emptyMap()))
        // B10 (بند ۸): Native همان ۹ رنگ `mb`؛ WebView در `jq` فقط ۶ رنگ دارد و teal/purple/stone را زمردی نشان می‌دهد.
        for (id in listOf("teal", "purple", "stone")) {
            assertEquals(id, MorePageRules.profileCard(base.copy(avatarColor = id)).avatarColor)
            assertEquals("emerald", MorePageRules.webViewMoreAvatarColor(id))
        }
        assertEquals("violet", MorePageRules.webViewMoreAvatarColor("violet"))
        assertEquals("emerald", MorePageRules.webViewMoreAvatarColor(null))
        assertEquals(9, MorePageRules.AVATAR_COLORS.size)
    }

    private class Profiles(private val profile: UserProfile?) : UserProfileRepository {
        var writes = 0
        override suspend fun get() = profile
        override suspend fun save(profile: UserProfile) { writes++ }
    }

    private class Stored(private val values: Map<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }

    @Test
    fun useCaseReadsProfileAndBackupDateWithoutWriting() = runBlocking {
        val profile = UserProfileJsonMapper.fromJson(JsonObject(emptyMap())).copy(fullName = "شهاب", mobile = "0912")
        val profiles = Profiles(profile)
        val stored = Stored(mapOf("hesabno:last_backup_date" to "1405/09/10"))
        val view = GetMorePageUseCase(profiles, stored)("1.2.3")
        assertEquals("شهاب", view.profile.name)
        assertEquals("همراه: 0912", view.profile.subtitle)
        assertEquals("آخرین پشتیبان: 1405/09/10", view.sections.last().items.last().description)
        assertEquals("1.2.3", view.version)
        assertEquals(0, profiles.writes)
        assertEquals(0, stored.writes)
        val empty = GetMorePageUseCase(Profiles(null), Stored(emptyMap()))(null)
        assertEquals("کاربر", empty.profile.name)
        assertEquals("1.0.2", empty.version)
    }
}
