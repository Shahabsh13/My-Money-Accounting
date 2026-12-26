package com.maymoney.app.domain.usecase.projects

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.ProjectFamilyEntry
import com.maymoney.app.domain.model.ProjectFamilyMetaRecord
import com.maymoney.app.domain.model.ProjectFamilyPageSource
import com.maymoney.app.domain.model.ProjectFamilyPageView
import com.maymoney.app.domain.model.ProjectFamilyRow
import com.maymoney.app.domain.model.ProjectFamilyTab

/**
 * قواعد خالص صفحهٔ فقط-خواندنی «مدیریت پروژه و خانواده» (بند ۴): پورت `render`/`itemMeta`/`usedNames` اسکریپت 077
 * (`077-hesabno-project-family-management.js`) با متن جعبهٔ خالی 087. هیچ چیز نمی‌نویسد.
 *
 * رفتار WebView بدون تغییر: زبانهٔ پیش‌فرض «پروژه‌ها»؛ ترتیب اصلی آرایه؛ آیکون = `meta[name].icon` (truthy) وگرنه آیکون
 * چرخشی `icons[type][index % 12]` با اندیس آرایهٔ اصلی؛ توضیح فقط اگر truthy؛ «استفاده‌شده در سند» و «حذف» غیرفعال برای
 * نامی که در `project`/`familyMember` اسناد آمده است.
 *
 * اصلاح‌های Native (اشکال‌های WebView به Kotlin منتقل نمی‌شوند؛ ممیزی «بند ۴»):
 * - **اصلاح ۱:** اعضای خانواده مثل انتخابگر فرم سند (`__hesabnoReadFamilyMembers` در 067) = کلید اصلی اگر ناخالی، وگرنه کلید
 *   قدیمی. WebView در این صفحه آرایهٔ خالی `[]` کلید اصلی را بر کلید قدیمی ناخالی ترجیح می‌دهد، پس صفحه «هنوز عضو خانواده‌ای
 *   تعریف نشده است.» می‌گوید در حالی که فرم سند همان اعضا را برای انتخاب نشان می‌دهد.
 * - **اصلاح ۲:** قلم `null`/شیء/آرایه (فقط از پشتیبان خراب) با متن بی‌معنی «null»، «[object Object]» یا «p,q» فهرست نمی‌شود
 *   و در شمار نمی‌آید؛ عدد/بولی مثل WebView با `String(…)`.
 * - **اصلاح ۳:** «استفاده‌شده در سند» با همان معیار یکتایی نام فرم ذخیره (`same`: فاصله‌های اضافه و بزرگی/کوچکی حروف مهم
 *   نیست) تشخیص داده می‌شود؛ WebView نام خام قلم را با نام پاک‌شدهٔ سند دقیقاً مقایسه می‌کند، پس «Home Office» با سند
 *   «home office» یا «  فضا  » با سند «فضا» قابل حذف می‌ماند و سند یتیم می‌شود.
 * - **اصلاح ۴:** «N مورد» با ارقام فارسی مثل همهٔ شمارنده‌های برنامه (`te`)؛ 077 `items.length` را لاتین می‌نویسد. شمار
 *   = تعداد ردیف‌های فهرست.
 */
object ProjectFamilyPageRules {
    const val PAGE_TITLE = "مدیریت پروژه و خانواده"
    const val USED_BADGE = "استفاده‌شده در سند"
    const val EDIT = "ویرایش"
    const val DELETE = "حذف"
    const val PROJECTS_TAB = "پروژه‌ها"
    const val MEMBERS_TAB = "اعضای خانواده"

    /** `icons.projects` در 077. */
    val PROJECT_ICONS: List<String> = listOf("🏢", "💼", "🛠️", "🏠", "✈️", "🛒", "🎓", "🎨", "💻", "🚗", "📦", "🌱")

    /** `icons.members` در 077. */
    val MEMBER_ICONS: List<String> =
        listOf("👤", "👩", "👨", "👶", "👧", "👦", "👵", "👴", "👨‍👩‍👧‍👦", "🧑‍🤝‍🧑", "🐣", "❤️")

    fun title(tab: ProjectFamilyTab): String = if (tab == ProjectFamilyTab.PROJECTS) PROJECTS_TAB else MEMBERS_TAB

    /** `kind` در 077. */
    fun kind(tab: ProjectFamilyTab): String = if (tab == ProjectFamilyTab.PROJECTS) "پروژه" else "عضو خانواده"

    fun addLabel(tab: ProjectFamilyTab): String = "افزودن " + kind(tab)

    /** متن جعبهٔ خالی که 087 جایگزین «هنوز موردی ثبت نشده است.» 077 می‌کند. */
    fun emptyText(tab: ProjectFamilyTab): String =
        if (tab == ProjectFamilyTab.PROJECTS) "هنوز پروژه‌ای تعریف نشده است." else "هنوز عضو خانواده‌ای تعریف نشده است."

    fun icons(tab: ProjectFamilyTab): List<String> = if (tab == ProjectFamilyTab.PROJECTS) PROJECT_ICONS else MEMBER_ICONS

    /** اقلام زبانه؛ اعضا با اصلاح ۱ (کلید اصلی ناخالی، وگرنه کلید قدیمی). */
    fun entries(source: ProjectFamilyPageSource, tab: ProjectFamilyTab): List<ProjectFamilyEntry> = when (tab) {
        ProjectFamilyTab.PROJECTS -> source.projects
        ProjectFamilyTab.MEMBERS -> source.familyMembers.ifEmpty { source.legacyFamilyMembers }
    }

    /** نمای کامل یک زبانه. */
    fun view(source: ProjectFamilyPageSource, tab: ProjectFamilyTab): ProjectFamilyPageView {
        val isProjects = tab == ProjectFamilyTab.PROJECTS
        val meta = (if (isProjects) source.projectMeta else source.familyMemberMeta).associateBy { it.name }
        val documents = if (isProjects) source.documentProjects else source.documentFamilyMembers
        val usedKeys = documents.map(::clean).filter { it.isNotEmpty() }.map(::sameKey).toSet()
        val icons = icons(tab)
        val rows = entries(source, tab).mapNotNull { entry ->
            val name = entry.name ?: return@mapNotNull null // اصلاح ۲
            row(name, entry.position, meta[name], icons, sameKey(clean(name)) in usedKeys)
        }
        return ProjectFamilyPageView(
            tab = tab,
            title = title(tab),
            countText = JalaliCalendar.toPersianDigits(rows.size.toString()) + " مورد",
            addLabel = addLabel(tab),
            emptyText = if (rows.isEmpty()) emptyText(tab) else null,
            rows = rows,
        )
    }

    /** `itemMeta` در 077: آیکون فراداده (truthy) یا آیکون چرخشی؛ توضیح truthy. */
    private fun row(name: String, position: Int, meta: ProjectFamilyMetaRecord?, icons: List<String>, used: Boolean): ProjectFamilyRow =
        ProjectFamilyRow(
            name = display(name),
            icon = meta?.icon?.takeIf { it.isNotEmpty() } ?: defaultIcon(icons, position),
            description = meta?.description?.takeIf { it.isNotEmpty() }?.let(::display),
            used = used,
            position = position,
        )

    /** `icons[type][index % icons[type].length]`. */
    fun defaultIcon(icons: List<String>, position: Int): String = icons[Math.floorMod(position, icons.size)]

    /** WebView (سند): `used.has(item)` — نام پاک‌شدهٔ اسناد در برابر نام **خام** قلم، حساس به بزرگی حروف. */
    fun webViewUsed(name: String, documents: List<String>): Boolean =
        documents.map(::clean).filter { it.isNotEmpty() }.contains(name)

    /** WebView (سند): `items.length + " مورد"` با ارقام لاتین و شمار همهٔ اقلام آرایه. */
    fun webViewCountText(count: Int): String = "$count مورد"

    /** `clean` در 077: هر دنبالهٔ فاصلهٔ JS (`\s`) یک فاصله و trim. */
    fun clean(value: String): String = value.replace(JS_SPACE, " ").trim(*JS_SPACE_CHARS)

    /** کلید `same` در 077 (`clean(...).toLocaleLowerCase()`). */
    fun sameKey(cleaned: String): String = cleaned.lowercase()

    /** نمایش متن در عنصر `white-space: nowrap`: فاصله/خط‌شکن‌های پشت‌سرهم یک فاصله و حذف از دو سر. */
    fun display(value: String): String = value.replace(CSS_SPACE, " ").trim(' ', '\t', '\n', '\r', '\u000C')

    private val CSS_SPACE = Regex("[ \\t\\n\\r\\u000C]+")
    private const val JS_SPACE_CLASS = "\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF"
    private val JS_SPACE = Regex("[$JS_SPACE_CLASS]+")
    private val JS_SPACE_CHARS: CharArray = (
        listOf('\t', '\n', '\u000B', '\u000C', '\r', ' ', '\u00A0', '\u1680', '\u2028', '\u2029', '\u202F', '\u205F', '\u3000', '\uFEFF') +
            ('\u2000'..'\u200A')
        ).toCharArray()
}
