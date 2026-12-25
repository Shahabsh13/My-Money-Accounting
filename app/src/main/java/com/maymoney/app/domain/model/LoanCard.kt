package com.maymoney.app.domain.model

/**
 * کارت یک وام یا خرید اقساطی پس از لایه‌های 195/197/105/069. متن‌های فارسی آماده‌اند و مبلغ‌ها Long (قالب‌بندی `Ze`
 * در UI). [secondLabel]/[secondAmount] خانهٔ دوم جدول است: «کل بازپرداخت:» وام، «پیش‌پرداخت نقدی:» یا «مانده
 * تقسیط‌شده:» خرید، و «مبلغ کل سهم:» صندوق قرعه‌کشی بی‌پیش‌پرداخت (پرسش ۱۴). [detailFallbackAmount] فقط وقتی پر است که 195/197 متن را ساده نکرده‌اند (تعداد اقساط خالی).
 */
data class LoanCard(
    val id: LegacyId?,
    val name: String,
    val badge: LoanTypeBadge,
    val iconKind: LoanIconKind,
    val glyph: String?,
    val seller: String?,
    val completed: Boolean,
    val hasOverdue: Boolean,
    val detailPrefix: String,
    val dateLabel: String,
    val countText: String,
    val countUnit: String,
    val detailFallbackAmount: Long?,
    val amountLabel: String,
    val amount: Long,
    val secondLabel: String,
    val secondAmount: Long,
    val secondIsDownPayment: Boolean,
    val paidLabel: String,
    val paidSum: Long,
    val paidCountText: String,
    val remainingLabel: String,
    val remaining: Long,
    val upfrontFee: Long?,
    val lotteryReceived: Boolean?,
    val lotteryNote: String?,
    val progressText: String,
    val progressPercent: Int,
    val linkText: String,
    val note: String,
    /** فاز C (C-5): ترتیب وام در `hesabno:loans` (کنش‌های حذف/ویرایش/قرعه). */
    val position: Int = -1,
)
