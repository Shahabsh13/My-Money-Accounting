package com.maymoney.app.domain.model

/**
 * دادهٔ خام فقط-خواندنی صفحهٔ «ویرایش پروفایل» (بند ۸، کامپوننت `Gq`).
 *
 * @property profile سطر `user_profile` (کلید WebView `hesabno:user_profile`) یا null اگر هنوز پروفایلی نیست.
 * @property themeRaw مقدار خام `hesabno:theme` (فقط `"light"` روشن است).
 * @property today امروز تهران `yyyy/MM/dd` با ارقام لاتین (`Rt`)، برای تاریخ عضویتِ فقط در حافظه (تصمیم ۷).
 */
data class ProfilePageSource(
    val profile: UserProfile?,
    val themeRaw: String?,
    val today: String,
)
