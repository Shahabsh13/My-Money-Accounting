package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.usecase.cheques.ChequePageRules

/**
 * N27 (نمونهٔ طراحی ۸، تأیید مالک ۲۰۲۶-۱۲-۳۱): نام کوتاه لوگوی رسمی بانک (کلید `assets/native/bank-logos.json`) برای نام بانک کارت
 * پیامک. اول با شناسهٔ بانک پردازشگر ([SmsBankCatalog]، نام برابر) و نگاشت ثابت [BY_ID]؛ وگرنه قاعدهٔ `resolveBank` (۰۶۹، «بانک X» ⇒ X).
 * کلید پیدا نشد یا لوگو در فایل نبود ⇒ صفحه آیکون عمومی بانک را می‌کشد. فقط نمایش؛ هیچ نوشتنی.
 */
object SmsBankLogos {
    /** شناسهٔ بانک پردازشگر ⇒ کلید لوگو (ویپاد لوگوی جدا ندارد ⇒ آیکون عمومی). */
    val BY_ID: Map<String, String> = mapOf(
        "ayandeh" to "آینده", "blu" to "بلوبانک", "keshavarzi" to "کشاورزی", "mellat" to "ملت", "melli" to "ملی",
        "parsian" to "پارسیان", "pasargad" to "پاسارگاد", "postbank" to "پست بانک", "refah" to "رفاه کارگران",
        "resalat" to "رسالت", "saderat" to "صادرات", "saman" to "سامان", "sepah" to "سپه", "shahr" to "شهر",
        "tejarat" to "تجارت", "mehr-iran" to "مهر ایران", "khavarmianeh" to "خاورمیانه", "maskan" to "مسکن",
        "eghtesad-novin" to "اقتصاد نوین", "sina" to "سینا", "dey" to "دی", "gardeshgari" to "گردشگری",
    )

    /** شناسهٔ بانک پردازشگر برای [bankName] (نام برابر فهرست کتابخانه) یا null. */
    fun bankId(bankName: String): String? {
        val name = bankName.trim()
        return SmsBankCatalog.banks.firstOrNull { it.name == name }?.id
    }

    /** کلید لوگو برای نام بانک کارت؛ null ⇒ آیکون عمومی. */
    fun keyFor(bankName: String?): String? {
        val name = bankName?.trim().orEmpty()
        if (name.isEmpty()) return null
        bankId(name)?.let { id -> BY_ID[id]?.let { return it } }
        return ChequePageRules.bankLogoKey(name)
    }
}
