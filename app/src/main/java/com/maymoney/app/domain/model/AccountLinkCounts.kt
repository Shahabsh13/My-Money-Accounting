package com.maymoney.app.domain.model

/**
 * شمار نام‌های سرفصل غیرخالی اسناد پس از یک گذر پیوند (B155): [linked] با شناسه پیوند خورد، [ambiguous] نام به بیش از یک سرفصل
 * می‌خورد و با نوع/گروه سند هم یکتا نشد یا سرفصلش شناسهٔ یکتا ندارد (شناسه null، رفتار با نام)، [unmatched] هیچ سرفصلی با آن نام نیست (برچسب سند مرکب مثل
 * «پرداخت مرکب» یا نام سرفصل حذف‌شده). [ambiguousNames] نام‌های مبهم (یکتا و مرتب).
 */
data class AccountLinkCounts(
    val linked: Int,
    val ambiguous: Int,
    val unmatched: Int,
    val ambiguousNames: List<String>,
)
