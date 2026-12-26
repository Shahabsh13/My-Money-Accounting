package com.maymoney.app.domain.model

/**
 * دادهٔ خام یک زبانهٔ «مدیریت پروژه و خانواده» برای نوشتن (فاز C، C-7b): همان آرایه و نقشهٔ فراداده‌ای که 077 با `read`/`readMeta`
 * می‌خواند و با `write` جایگزین می‌کند.
 *
 * @property items اقلام خام به ترتیب آرایه (قلم غیررشته‌ای با `valueJson`، بی‌اتلاف). برای اعضا: کلید اصلی اگر ناخالی، وگرنه کلید
 *   قدیمی (همان انتخاب نمایش، اصلاح ۱ بند ۴).
 * @property entries همان اقلام با نام نمایشی (`String(…)` عدد/بولی؛ null برای قلم نامعتبر)، هم‌اندیس با [items].
 * @property meta فرادادهٔ خام (`hesabno:projectMeta`/`hesabno:familyMemberMeta`) به ترتیب کلیدها، با کلیدهای ناشناخته در `extraJson`.
 * @property metaRecords همان فراداده با آیکون/توضیح truthy (`meta.icon ||` در 077).
 * @property documentNames مقدارهای متمایز ناخالی ستون صریح `project`/`familyMember` اسناد (قاعدهٔ مالک: فقط از فیلد صریح).
 */
data class ProjectFamilyCatalog(
    val tab: ProjectFamilyTab,
    val items: List<CatalogItem>,
    val entries: List<ProjectFamilyEntry>,
    val meta: List<CatalogMeta>,
    val metaRecords: List<ProjectFamilyMetaRecord>,
    val documentNames: List<String>,
)
