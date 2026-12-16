package com.maymoney.app.domain.model

/**
 * نشان کنار نام حساب در ردیف «تراکنش‌های «X»» صفحهٔ «ریز سرفصل» (اسکریپت 139): [logoCandidates] نام‌های کوتاه لوگوی رسمی بانک
 * به ترتیب اولویت (اولین لوگوی موجود رسم می‌شود) و [glyph] شکلکی که وقتی هیچ لوگویی نیست رسم می‌شود.
 */
data class ReportAccountMark(val logoCandidates: List<String>, val glyph: String)
