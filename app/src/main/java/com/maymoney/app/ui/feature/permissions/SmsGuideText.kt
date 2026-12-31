package com.maymoney.app.ui.feature.permissions

/**
 * B180 ⇒ B210 (UI-M8، تأیید مالک ۲۰۲۶-۱۲-۳۱): راهنمای کارت «پیامک‌ها» (دریافت پیامک بانکی وقتی برنامه بسته است) روی **همهٔ** گوشی‌ها
 * با دو زبانهٔ [SmsGuideBrand]؛ زبانهٔ آغازین از سازندهٔ گوشی ([initialBrand]). «شمارهٔ فرستندهٔ بانک» از این کارت به صفحهٔ «پیام بانک»
 * رفت (A6)؛ [SENDER] همان متن دکمهٔ تازه است.
 */
object SmsGuideText {
    const val TITLE = "راهنمای دریافت پیامک وقتی برنامه بسته است"
    val STEPS: List<String> = listOf(
        "۱. در تنظیمات برنامه «شروع خودکار» (Autostart) را روشن کنید.",
        "۲. در «مجوزهای برنامه» ← «سایر مجوزها»، «پیامک سرویس» (Service SMS) را «اجازه» دهید.",
        "۳. «صرفه‌جویی باتری» برنامه را «بدون محدودیت» بگذارید.",
    )
    val SAMSUNG_STEPS: List<String> = listOf(
        "۱. اگر اجازهٔ پیامک خاکستری بود: اطلاعات برنامه ← منوی ⋮ ← «اجازهٔ تنظیمات محدودشده».",
        "۲. تنظیمات ← باتری ← محدودیت‌های استفاده در پس‌زمینه ← «برنامه‌های هرگز خواب‌نرفته»، مای مانی را اضافه کنید.",
        "۳. باتری برنامه را «بدون محدودیت» بگذارید.",
    )
    const val APP_SETTINGS = "تنظیمات برنامه"
    const val SENDER = "شمارهٔ فرستندهٔ بانک"

    fun steps(brand: SmsGuideBrand): List<String> = when (brand) {
        SmsGuideBrand.XIAOMI -> STEPS
        SmsGuideBrand.SAMSUNG -> SAMSUNG_STEPS
    }

    /** سازندهٔ گوشی شیائومی/ردمی/پوکو (`Build.MANUFACTURER`/`Build.BRAND`). */
    fun isXiaomiFamily(manufacturer: String?, brand: String?): Boolean =
        listOf(manufacturer, brand).any { v -> v != null && listOf("xiaomi", "redmi", "poco").any { v.lowercase().contains(it) } }

    /** سامسونگ (`Build.MANUFACTURER`/`Build.BRAND`). */
    fun isSamsung(manufacturer: String?, brand: String?): Boolean =
        listOf(manufacturer, brand).any { v -> v != null && v.lowercase().contains("samsung") }

    /** زبانهٔ آغازین: سامسونگ ⇒ «سامسونگ»؛ هر گوشی دیگر (شیائومی/پوکو و بقیه) ⇒ «شیائومی / پوکو». */
    fun initialBrand(manufacturer: String?, brand: String?): SmsGuideBrand =
        if (isSamsung(manufacturer, brand) && !isXiaomiFamily(manufacturer, brand)) SmsGuideBrand.SAMSUNG else SmsGuideBrand.XIAOMI
}
