package com.maymoney.app.domain.model

/**
 * یک قلم فهرست پروژه‌ها یا اعضای خانواده برای صفحهٔ «مدیریت پروژه و خانواده» (بند ۴).
 *
 * @property position جای قلم در آرایهٔ اصلی (آیکون پیش‌فرض WebView با همین اندیس چرخشی انتخاب می‌شود).
 * @property name نام قلم: رشته، یا `String(…)` عدد/بولی؛ null برای `null`/شیء/آرایه که نام معتبر نیستند.
 * @property webViewText همان متنی که WebView (`escapeHtml(item)` در 077) نشان می‌دهد، حتی برای قلم نامعتبر
 *   («null»، «[object Object]»، «p,q»)؛ فقط برای مستندسازی رفتار WebView در آزمون‌ها.
 */
data class ProjectFamilyEntry(
    val position: Int,
    val name: String?,
    val webViewText: String,
)
