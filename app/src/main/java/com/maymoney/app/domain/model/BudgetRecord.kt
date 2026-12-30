package com.maymoney.app.domain.model

/**
 * قلم `hesabno:budgets` همان‌طور که صفحهٔ «بودجه‌بندی هوشمند» (`Mq`) آن را می‌خواند (۵k).
 *
 * [periodYear] و [periodMonth] متن مقدار JSON‌اند (رشته همان‌طور که هست، عدد مثل `1405`/`9` به رشتهٔ ارقام). `Mq` آن‌ها را
 * با `===` با رشته‌های سال/ماه امروز مقایسه می‌کند و مقدار عددی را هرگز نمی‌بیند؛ Native عددی مقایسه می‌کند (اصلاح ۱ ۵k).
 * [limitAmount] نبودِ مبلغ را null نگه می‌دارد (در JS `NaN` می‌شد؛ قواعد آن را صفر می‌گیرند).
 */
data class BudgetRecord(
    /** ترتیب در آرایهٔ اصلی JS. */
    val position: Int,
    val id: LegacyId?,
    val title: String?,
    val category: String?,
    val period: String?,
    val periodYear: String?,
    val periodMonth: String?,
    val limitAmount: Long?,
    /** `rollover` فقط وقتی true است که مقدار JSON بولی `true` باشد. */
    val rollover: Boolean,
    /** «آستانه هشدار مصرف» ذخیره‌شده (B59، تصمیم مالک 2026-12-22: رنگ کارت از همین درصد زرد می‌شود)؛ null یعنی نیست. */
    val alertThresholdPercent: Long? = null,
    /** B156: شناسهٔ سرفصل پیوندخوردهٔ [category] (ستون `budgets.categoryId`)؛ null = تطبیق با نام. */
    val categoryId: String? = null,
)
