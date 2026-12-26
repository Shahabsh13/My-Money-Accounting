package com.maymoney.app.domain.usecase.projects

import com.maymoney.app.domain.model.CatalogItem
import com.maymoney.app.domain.model.CatalogMeta
import com.maymoney.app.domain.model.ProjectFamilyCatalog
import com.maymoney.app.domain.model.ProjectFamilyFormDraft
import com.maymoney.app.domain.model.ProjectFamilyTab
import com.maymoney.app.domain.model.ProjectFamilyWriteResult
import com.maymoney.app.domain.usecase.projects.ProjectFamilyPageRules.clean
import com.maymoney.app.domain.usecase.projects.ProjectFamilyPageRules.sameKey

/**
 * قواعد خالص نوشتن «مدیریت پروژه و خانواده» (فاز C، C-7b): پورت `openModal`، `renderModal` (متن‌ها) و شاخه‌های «save-modal» و
 * «delete» در `onClick` اسکریپت 077 (`077-hesabno-project-family-management.js`). نوشتن فقط از راه [ProjectFamilyWriteResult.Saved]
 * و مخزن Native است.
 *
 * رفتار WebView بی‌تغییر: نام و توضیح با `clean` (فاصله‌های پشت‌سرهم یکی و trim)؛ ترتیب بررسی «نام را وارد کنید.» ← «این نام قبلاً
 * ثبت شده است.» (`same`: بی‌توجه به بزرگی حروف) ← «… نامش قابل تغییر نیست.» (قلم استفاده‌شده با نام تازه)؛ افزودن به انتهای آرایه؛
 * ویرایش در همان اندیس و انتقال فراداده به نام تازه (`meta[name] = meta[oldName] || {}`، `delete meta[oldName]`)؛ فرادادهٔ نام =
 * `{icon, description}`؛ حذف قلم استفاده‌نشده با `splice` و حذف فرادادهٔ آن؛ پیام‌های صفحه همان متن‌ها.
 *
 * اصلاح‌های Native (ممیزی «فاز C — C-7b»):
 * - **B109:** اعضا از همان فهرستی نوشته می‌شوند که صفحه نشان می‌دهد ([ProjectFamilyCatalog.items]: کلید اصلی ناخالی، وگرنه کلید
 *   قدیمی). WebView با کلید اصلی `[]` فهرست خالی می‌خواند و افزودن یک عضو هر دو کلید را فقط با همان عضو می‌نویسد ⇒ اعضای کلید قدیمی پاک
 *   می‌شوند.
 * - **B110:** «استفاده‌شده در سند» در نگهبان حذف و تغییر نام با همان معیار نمایش (اصلاح ۳ بند ۴: `same`) سنجیده می‌شود؛ WebView نام خام
 *   قلم را با نام پاک‌شدهٔ سند دقیقاً مقایسه می‌کند و «Home Office» با سند «home office» حذف یا تغییر نام می‌پذیرد ⇒ سند یتیم.
 * - **B111:** ذخیره کلیدهای ناشناختهٔ فرادادهٔ همان نام (یا نام قبلی) را نگه می‌دارد و فقط `icon`/`description` را عوض می‌کند؛ WebView
 *   شیء فراداده را از نو با دو کلید می‌سازد.
 * - **B112:** حذف یک قلم، فراداده‌ای را که قلم هم‌نام دیگری هنوز دارد پاک نمی‌کند.
 * (B113، نگه داشتن نام/توضیح تایپ‌شده با لمس آیکون یا ذخیرهٔ ناموفق، در ViewModel است.)
 */
object ProjectFamilyWriteRules {
    const val NAME_REQUIRED = "نام را وارد کنید."
    const val DUPLICATE = "این نام قبلاً ثبت شده است."
    const val USED_RENAME = "این مورد در اسناد استفاده شده و نامش قابل تغییر نیست."
    const val USED_DELETE = "این مورد در اسناد استفاده شده و قابل حذف نیست."
    const val ADDED = "مورد جدید اضافه شد."
    const val SAVED = "تغییرات ذخیره شد."
    const val DELETED = "مورد حذف شد."
    const val ICON_LABEL = "آیکون"
    const val DESCRIPTION_LABEL = "توضیحات"
    const val NAME_PLACEHOLDER = "مثلاً نام مورد نظر"
    const val DESCRIPTION_PLACEHOLDER = "توضیح کوتاه و اختیاری"
    const val CLOSE = "×"

    fun title(tab: ProjectFamilyTab, edit: Boolean): String = (if (edit) "ویرایش " else "افزودن ") + ProjectFamilyPageRules.kind(tab)

    fun nameLabel(tab: ProjectFamilyTab): String = "نام " + ProjectFamilyPageRules.kind(tab)

    fun submit(tab: ProjectFamilyTab, edit: Boolean): String = if (edit) "ذخیره تغییرات" else "افزودن " + ProjectFamilyPageRules.kind(tab)

    /** `openModal(index)`: تازه ⇒ آیکون اول و خالی؛ ویرایش ⇒ `items[index]` و `itemMeta`. */
    fun openForm(catalog: ProjectFamilyCatalog, index: Int): ProjectFamilyFormDraft {
        val icons = ProjectFamilyPageRules.icons(catalog.tab)
        if (index == -1) return ProjectFamilyFormDraft(-1, "", icons[0], "")
        val entry = catalog.entries[index]
        val record = entry.name?.let { n -> catalog.metaRecords.firstOrNull { it.name == n } }
        return ProjectFamilyFormDraft(
            index = index,
            name = entry.name ?: entry.webViewText,
            icon = record?.icon?.takeIf { it.isNotEmpty() } ?: ProjectFamilyPageRules.defaultIcon(icons, index),
            description = record?.description?.takeIf { it.isNotEmpty() } ?: "",
        )
    }

    /** B110: آیا نام [name] در اسناد آمده است (همان `same` نمایش). */
    fun used(catalog: ProjectFamilyCatalog, name: String?): Boolean {
        if (name == null) return false
        val key = sameKey(clean(name))
        return catalog.documentNames.any { doc -> clean(doc).let { it.isNotEmpty() && sameKey(it) == key } }
    }

    /** WebView: `usedNames(type).has(name)` (نام پاک‌شدهٔ اسناد در برابر نام خام، دقیق). */
    fun webViewUsed(catalog: ProjectFamilyCatalog, name: String?): Boolean =
        name != null && catalog.documentNames.map(::clean).any { it.isNotEmpty() && it == name }

    /** شاخهٔ «save-modal»: [nameInput]/[descriptionInput] مقدار ورودی‌ها هنگام ذخیره. */
    fun save(catalog: ProjectFamilyCatalog, draft: ProjectFamilyFormDraft, nameInput: String, descriptionInput: String): ProjectFamilyWriteResult {
        val name = clean(nameInput)
        val description = clean(descriptionInput)
        if (name.isEmpty()) return ProjectFamilyWriteResult.Refused(NAME_REQUIRED)
        val index = draft.index
        val key = sameKey(name)
        val duplicate = catalog.entries.withIndex().any { (i, e) -> i != index && e.name != null && sameKey(clean(e.name)) == key }
        if (duplicate) return ProjectFamilyWriteResult.Refused(DUPLICATE)
        val old = if (index == -1) null else catalog.entries[index]
        if (old != null && used(catalog, old.name) && sameKey(clean(old.name ?: "")) != key) {
            return ProjectFamilyWriteResult.Refused(USED_RENAME)
        }
        val items = catalog.items.toMutableList()
        val meta = LinkedHashMap<String, CatalogMeta>().apply { catalog.meta.sortedBy { it.position }.forEach { put(it.name, it) } }
        val renamed = old != null && catalog.items[index].name != name
        val oldKey = old?.name
        // B111: کلیدهای ناشناختهٔ فرادادهٔ نام قبلی (تغییر نام) یا همین نام.
        val previous = if (renamed && oldKey != null) meta[oldKey] else meta[name]
        val extras = previous?.takeIf { it.valueJson == null }?.extraJson
        if (index == -1) {
            items += CatalogItem(catalog.items.firstOrNull()?.sourceKey ?: "", items.size, name, null)
        } else if (renamed) {
            items[index] = CatalogItem(catalog.items[index].sourceKey, index, name, null)
            meta[name] = (oldKey?.let { meta[it] } ?: emptyMeta(name)).copy(name = name)
            if (oldKey != null) meta.remove(oldKey)
        }
        meta[name] = CatalogMeta(sourceKey = previous?.sourceKey ?: "", position = 0, name = name, icon = draft.icon,
            description = description, valueJson = null, extraJson = extras)
        return ProjectFamilyWriteResult.Saved(renumber(items), renumberMeta(meta.values), if (index == -1) ADDED else SAVED)
    }

    /** شاخهٔ «delete». */
    fun delete(catalog: ProjectFamilyCatalog, index: Int): ProjectFamilyWriteResult {
        val entry = catalog.entries[index]
        if (used(catalog, entry.name)) return ProjectFamilyWriteResult.Refused(USED_DELETE)
        val items = catalog.items.toMutableList().apply { removeAt(index) }
        val name = entry.name
        // B112: فرادادهٔ نامی که قلم دیگری هنوز دارد می‌ماند.
        val stillNamed = name != null && catalog.entries.withIndex().any { (i, e) -> i != index && e.name == name }
        val meta = catalog.meta.sortedBy { it.position }.filter { name == null || stillNamed || it.name != name }
        return ProjectFamilyWriteResult.Saved(renumber(items), renumberMeta(meta), DELETED)
    }

    private fun emptyMeta(name: String) = CatalogMeta("", 0, name, null, null, null, null)

    private fun renumber(items: List<CatalogItem>) = items.mapIndexed { i, it -> it.copy(position = i) }

    private fun renumberMeta(meta: Collection<CatalogMeta>) = meta.mapIndexed { i, it -> it.copy(position = i) }
}
