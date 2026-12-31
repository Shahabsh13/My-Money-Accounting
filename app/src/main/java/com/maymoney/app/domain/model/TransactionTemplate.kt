package com.maymoney.app.domain.model

/**
 * قالب پیش‌پر فرم ثبت سند از یک میانبر (`J(type, shortcut)` ← `initialShortcut` در `Vq`): نوع، مبلغ رشته‌ای،
 * نام حساب ردیف اول (`to`) و دوم (`from`)، شرح و نام میانبر.
 */
data class TransactionTemplate(
    val type: String,
    val amount: String?,
    val to: String?,
    val from: String?,
    val description: String?,
    val name: String?,
    /** فاز C (C-2): پروژه و عضو خانوادهٔ میانبر (`n.project`/`n.familyMember`). */
    val project: String? = null,
    val familyMember: String? = null,
    /**
     * فرم سند از اعلان پیامک بانکی (B178، ۲۰۲۶-۱۲-۳۰؛ رفتار تازه): تاریخ شمسی `yyyy/MM/dd` و ساعت `HH:mm:ss` پیامک. null ⇒ مثل
     * پیش (تاریخ = حد تاریخ سند، ساعت = لحظهٔ ثبت). تاریخ دیرتر از حد تاریخ سند همان حد می‌شود.
     */
    val date: String? = null,
    val time: String? = null,
    /** B215/N29: شناسهٔ حساب ردیف دوم (پیامک بانک)؛ حساب‌های هم‌نام با شناسه جدا می‌شوند. null ⇒ فقط نام [from]. */
    val fromId: String? = null,
)
