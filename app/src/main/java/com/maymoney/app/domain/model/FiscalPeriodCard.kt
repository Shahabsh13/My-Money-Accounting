package com.maymoney.app.domain.model

/**
 * کارت یک دوره در فهرست «دوره‌های مالی».
 *
 * @property titleText عنوان بدون «سال مالی» با ارقام فارسی (`ze`).
 * @property showsYearBadge نشان «سال مالی» کنار عنوان.
 * @property open «باز- فعال جاری» (`!isClosed && status !== "closed"`)، وگرنه «بسته - غیرفعال».
 * @property startText تاریخ شروع با برچسب اسکریپت 105 («شنبه، ۱ فروردین ۱۴۰۵») یا «—».
 * @property footerLabel «سود جاری:»، «زیان جاری:» یا «سود قطعی:».
 * @property footerAmount مبلغ پایین کارت (برای سود/زیان جاری مقدار مطلق؛ برای «سود قطعی» علامت‌دار).
 */
data class FiscalPeriodCard(
    val period: FiscalPeriodRecord,
    val titleText: String,
    val showsYearBadge: Boolean,
    val open: Boolean,
    val statusText: String,
    val startText: String,
    val endText: String,
    val footerLabel: String,
    val footerAmount: Long,
    val footerTone: FiscalCardTone,
    val invalidAmount: Boolean,
)
