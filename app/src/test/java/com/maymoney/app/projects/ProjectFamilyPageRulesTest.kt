package com.maymoney.app.projects

import com.maymoney.app.data.local.entity.CatalogItemEntity
import com.maymoney.app.data.local.entity.CatalogMetaEntity
import com.maymoney.app.data.mapper.ProjectFamilyPageMapper
import com.maymoney.app.domain.model.ProjectFamilyPageView
import com.maymoney.app.domain.model.ProjectFamilyTab
import com.maymoney.app.domain.usecase.projects.GetProjectFamilyPageUseCase
import com.maymoney.app.domain.usecase.projects.ProjectFamilyPageRules
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قواعد صفحهٔ «مدیریت پروژه و خانواده» (بند ۴-۱) در برابر مرجع WebView (`projects/projects-family-reference.json`: اسکریپت
 * 077 با متن جعبهٔ خالی 087 و ترمیم کلید اعضای 109، Chromium ۳۹۳×۸۷۳) در نُه سناریو: دادهٔ نمونه (فراداده، آیکون خالی،
 * بی‌فراداده، نام بلند، نام لاتین، اسناد با فاصلهٔ اضافه)، خالی، فقط کلید قدیمی اعضا، کلید اصلی `[]`/شیء/JSON نامعتبر،
 * اقلام غیررشته‌ای، چرخش ۱۴ آیکون پیش‌فرض و تطبیق «استفاده‌شده در سند». هر انحراف عمدی (اصلاح‌های ۱ تا ۴ ممیزی بند ۴) با
 * «اصلاح N» علامت خورده و رفتار WebView همان‌جا هم assert می‌شود (مستند).
 */
class ProjectFamilyPageRulesTest {
    private fun JsonObject.s(key: String) = this[key]!!.jsonPrimitive.content
    private fun JsonObject.sOrNull(key: String) = this[key]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content
    private fun JsonObject.b(key: String) = this[key]!!.jsonPrimitive.boolean
    private fun tabRef(scenario: String, tab: ProjectFamilyTab): JsonObject =
        ProjectFamilyTestData.scenario(scenario)[if (tab == ProjectFamilyTab.PROJECTS) "projects" else "members"]!!.jsonObject
    private fun rows(ref: JsonObject) = ref["rows"]!!.jsonArray.map { it.jsonObject }
    private fun view(scenario: String, tab: ProjectFamilyTab): ProjectFamilyPageView =
        ProjectFamilyPageRules.view(ProjectFamilyTestData.source(scenario), tab)

    /**
     * نمای Native را با مرجع می‌سنجد. [usedFix] نام ردیف‌هایی است که فقط با اصلاح ۳ «استفاده‌شده» می‌شوند؛ [skip] متن WebView
     * ردیف‌هایی که اصلاح ۲ فهرست نمی‌کند.
     */
    private fun check(scenario: String, tab: ProjectFamilyTab, usedFix: Set<String> = emptySet(), skip: Set<String> = emptySet()) {
        val ref = tabRef(scenario, tab)
        val v = view(scenario, tab)
        assertEquals(ProjectFamilyPageRules.title(tab), ref.s("title"))
        assertEquals(ProjectFamilyPageRules.title(tab), ref.s("active"))
        assertEquals(v.title, ref.s("title"))
        assertEquals("＋ " + v.addLabel, ref.s("add"))
        val refRows = rows(ref)
        // اصلاح ۴: WebView `items.length` لاتین (و با اقلام نامعتبر)؛ Native ارقام فارسی و شمار ردیف‌ها.
        assertEquals(ProjectFamilyPageRules.webViewCountText(refRows.size), ref.s("count"))
        val shown = refRows.filter { it.s("name") !in skip }
        assertEquals(com.maymoney.app.domain.JalaliCalendar.toPersianDigits(shown.size.toString()) + " مورد", v.countText)
        assertEquals(ref.sOrNull("empty"), if (refRows.isEmpty()) v.emptyText else null)
        assertEquals(scenario, shown.size, v.rows.size)
        shown.forEachIndexed { i, r ->
            val row = v.rows[i]
            assertEquals(ProjectFamilyPageRules.display(r.s("name")), row.name)
            assertEquals(r.s("icon"), row.icon)
            assertEquals(r.sOrNull("description")?.let(ProjectFamilyPageRules::display), row.description)
            assertEquals(ProjectFamilyPageRules.EDIT, r.s("edit"))
            assertEquals(ProjectFamilyPageRules.DELETE, r.s("del"))
            if (r.b("used")) assertEquals(ProjectFamilyPageRules.USED_BADGE, r.s("usedText"))
            assertEquals(r.b("used"), r.b("deleteDisabled"))
            val fixed = r.s("name") in usedFix
            assertEquals("${r.s("name")} used", r.b("used") || fixed, row.used)
            assertEquals(!(r.b("used") || fixed), row.deleteEnabled)
            if (fixed) assertFalse("WebView: ${r.s("name")} قابل حذف می‌ماند", r.b("used"))
        }
    }

    @Test
    fun headerAndEmptyStatesMatchWebView() {
        val header = ProjectFamilyTestData.scenario("seed")["header"]!!.jsonObject
        assertEquals(ProjectFamilyPageRules.PAGE_TITLE, header.s("title"))
        assertEquals("‹", header.s("back"))
        assertEquals(listOf(ProjectFamilyPageRules.PROJECTS_TAB, ProjectFamilyPageRules.MEMBERS_TAB), header["tabs"]!!.jsonArray.map { it.jsonPrimitive.content })
        for (tab in ProjectFamilyTab.values()) {
            check("empty", tab)
            val v = view("empty", tab)
            assertEquals(ProjectFamilyPageRules.emptyText(tab), v.emptyText)
            assertEquals("۰ مورد", v.countText)
            assertTrue(v.rows.isEmpty())
        }
        assertEquals("هنوز پروژه‌ای تعریف نشده است.", tabRef("empty", ProjectFamilyTab.PROJECTS).s("empty"))
        assertEquals("هنوز عضو خانواده‌ای تعریف نشده است.", tabRef("empty", ProjectFamilyTab.MEMBERS).s("empty"))
        for (name in listOf("seed", "empty", "legacyOnly", "used")) assertTrue(ProjectFamilyTestData.scenario(name)["errors"]!!.jsonArray.isEmpty())
    }

    @Test
    fun seedMatchesWebViewWithFix3ForCaseInsensitiveUse() {
        // اصلاح ۳: سند «home office» نام «Home Office» را «استفاده‌شده» می‌کند (WebView حساس به بزرگی حروف).
        check("seed", ProjectFamilyTab.PROJECTS, usedFix = setOf("Home Office"))
        check("seed", ProjectFamilyTab.MEMBERS)
        val p = view("seed", ProjectFamilyTab.PROJECTS)
        assertEquals("۸ مورد", p.countText)
        assertEquals("✈️", p.rows[1].icon)
        assertTrue(p.rows[2].used) // سند «  شرکت   آریا » پاک‌شده = «شرکت آریا» (همان WebView)
        assertEquals("🛒", p.rows[5].icon) // آیکون خالی ⇒ آیکون چرخشی اندیس ۵
        assertNull(p.rows[2].description) // توضیح خالی ⇒ بدون سطر توضیح
        val m = view("seed", ProjectFamilyTab.MEMBERS)
        assertTrue(m.rows[0].used) // سند « همسر »
        assertEquals("👧", m.rows[4].icon) // بی‌فراداده: MEMBER_ICONS[4]
    }

    @Test
    fun fix1FamilyMembersFallBackLikeTheDocumentFormPicker() {
        check("legacyOnly", ProjectFamilyTab.MEMBERS)
        assertEquals(listOf("الف", "ب"), view("legacyOnly", ProjectFamilyTab.MEMBERS).rows.map { it.name })
        assertEquals("👨", view("legacyOnly", ProjectFamilyTab.MEMBERS).rows[1].icon)
        // کلید اصلی شیء یا JSON نامعتبر: 109 هنگام بارگذاری کلید قدیمی را جای آن می‌نویسد؛ Native همان را فقط می‌خواند.
        check("objectPrimary", ProjectFamilyTab.MEMBERS)
        check("invalidPrimary", ProjectFamilyTab.MEMBERS)
        check("invalidPrimary", ProjectFamilyTab.PROJECTS)
        // اصلاح ۱: کلید اصلی `[]` + کلید قدیمی ناخالی. WebView: صفحه خالی ولی انتخابگر فرم سند (`__hesabnoReadFamilyMembers`) هر دو.
        val ref = tabRef("emptyPrimary", ProjectFamilyTab.MEMBERS)
        assertTrue(rows(ref).isEmpty())
        assertEquals("هنوز عضو خانواده‌ای تعریف نشده است.", ref.s("empty"))
        val picker = ProjectFamilyTestData.scenario("emptyPrimary")["picker"]!!.jsonObject["members"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(listOf("الف", "ب"), picker)
        val v = view("emptyPrimary", ProjectFamilyTab.MEMBERS)
        assertEquals(picker, v.rows.map { it.name })
        assertEquals("۲ مورد", v.countText)
        assertNull(v.emptyText)
        assertEquals(listOf("👤", "👩"), v.rows.map { it.icon })
        for (name in listOf("seed", "legacyOnly", "objectPrimary", "invalidPrimary", "used")) {
            val pick = ProjectFamilyTestData.scenario(name)["picker"]!!.jsonObject["members"]!!.jsonArray.map { it.jsonPrimitive.content }
            assertEquals(name, pick, view(name, ProjectFamilyTab.MEMBERS).rows.map { it.name })
        }
    }

    @Test
    fun fix2InvalidEntriesAreNotListed() {
        // اصلاح ۲: null/شیء/آرایه («null»، «[object Object]»، «p,q» در WebView) فهرست نمی‌شوند؛ عدد/بولی مثل WebView.
        check("nonString", ProjectFamilyTab.PROJECTS, skip = setOf("null", "[object Object]", "p,q"))
        val v = view("nonString", ProjectFamilyTab.PROJECTS)
        assertEquals(listOf("5", "true", "عادی", "0", ""), v.rows.map { it.name })
        assertEquals(listOf("🎨", "🚗", "🛒", "🎓", "🎨"), v.rows.map { it.icon }) // آیکون پیش‌فرض با اندیس آرایهٔ اصلی
        assertEquals("فاصله دار", v.rows[1].description) // نمایش `nowrap`
        assertNull(v.rows[2].description) // فرادادهٔ غیرشیء
        assertEquals("۵ مورد", v.countText)
        assertEquals("8 مورد", tabRef("nonString", ProjectFamilyTab.PROJECTS).s("count"))
    }

    @Test
    fun defaultIconsCycleEveryTwelve() {
        check("cycle", ProjectFamilyTab.PROJECTS)
        val icons = view("cycle", ProjectFamilyTab.PROJECTS).rows.map { it.icon }
        assertEquals(ProjectFamilyPageRules.PROJECT_ICONS + ProjectFamilyPageRules.PROJECT_ICONS.take(2), icons)
        assertEquals("👤", ProjectFamilyPageRules.defaultIcon(ProjectFamilyPageRules.MEMBER_ICONS, 12))
    }

    @Test
    fun fix3UsedNamesFollowTheSameNameRule() {
        // اصلاح ۳: «  فضا  » (سند «فضا»)، «Home Office» (سند «home office») و «Ali» (سند «ali») استفاده‌شده‌اند.
        check("used", ProjectFamilyTab.PROJECTS, usedFix = setOf("  فضا  ", "Home Office"))
        check("used", ProjectFamilyTab.MEMBERS, usedFix = setOf("Ali"))
        val p = view("used", ProjectFamilyTab.PROJECTS)
        assertEquals(listOf(true, true, true, false), p.rows.map { it.used })
        assertEquals("فضا", p.rows[0].name)
        assertEquals(listOf(true, true), view("used", ProjectFamilyTab.MEMBERS).rows.map { it.used }) // «مریم\n» پاک‌شده
    }

    @Test
    fun webViewUsedReproducesEveryReferenceBadge() {
        // سند رفتار WebView: `used.has(item)` با نام خام قلم، برای همهٔ ردیف‌های رشته‌ای همهٔ سناریوها.
        val names = listOf("seed", "empty", "legacyOnly", "emptyPrimary", "objectPrimary", "invalidPrimary", "nonString", "cycle", "used")
        for (name in names) for (tab in ProjectFamilyTab.values()) {
            val src = ProjectFamilyTestData.source(name)
            val docs = if (tab == ProjectFamilyTab.PROJECTS) src.documentProjects else src.documentFamilyMembers
            val raw = ProjectFamilyPageRules.entries(src, tab).associateBy { it.webViewText }
            for (r in rows(tabRef(name, tab))) {
                if (raw[r.s("name")]?.name == null) continue
                assertEquals("$name ${r.s("name")}", r.b("used"), ProjectFamilyPageRules.webViewUsed(r.s("name"), docs))
            }
        }
    }

    @Test
    fun mapperFollowsJsString() {
        fun item(json: String) = ProjectFamilyPageMapper.entry(CatalogItemEntity(sourceKey = "hesabno:projects", position = 3, name = null, valueJson = json))
        assertEquals("5", item("5").name)
        assertEquals("5", item("5.0").name)
        assertEquals("1000", item("1e3").name)
        assertEquals("0.5", item("0.5").name)
        assertEquals("true", item("true").name)
        assertNull(item("null").name)
        assertEquals("null", item("null").webViewText)
        assertNull(item("{\"a\":1}").name)
        assertEquals("[object Object]", item("{\"a\":1}").webViewText)
        assertEquals("p,,q", item("[\"p\",null,\"q\"]").webViewText)
        assertEquals("نام", ProjectFamilyPageMapper.entry(CatalogItemEntity(sourceKey = "k", position = 0, name = "نام", valueJson = null)).name)
        fun meta(icon: String?, extra: String?, value: String? = null) = ProjectFamilyPageMapper.meta(
            CatalogMetaEntity(sourceKey = "hesabno:projectMeta", position = 0, name = "x", icon = icon, description = null, valueJson = value, extraJson = extra),
        )
        assertEquals("🏠", meta("🏠", null).icon)
        assertEquals("7", meta(null, "{\"icon\":7}").icon) // `meta.icon ||` با عدد
        assertNull(meta(null, "{\"icon\":0}").icon)
        assertNull(meta(null, null, "\"str\"").icon)
    }

    @Test
    fun useCaseOnlyReads() = runBlocking {
        val repo = ProjectFamilyTestData.Repo(ProjectFamilyTestData.source("seed"))
        val src = GetProjectFamilyPageUseCase(repo)()
        assertEquals(7, repo.reads)
        assertEquals(8, src.projects.size)
        assertEquals(listOf("  شرکت   آریا ", "home office", "سفر شمال"), src.documentProjects)
    }
}
