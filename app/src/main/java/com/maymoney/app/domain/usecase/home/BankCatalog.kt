package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.BankInfo

/**
 * فهرست بانک‌ها (`fs`) و تشخیص بانک از نام (`yk`) هستهٔ WebView، به همان ترتیب آزمون‌های regex.
 * تطبیق‌ها بدون حساسیت به حروف و روی `trim().lowercase()` انجام می‌شوند.
 */
object BankCatalog {
    val banks: List<BankInfo> = listOf(
        BankInfo("بانک مسکن", "مسکن", 0xFFFDEEE9),
        BankInfo("بانک دی", "دی", 0xFFE0F7FA),
        BankInfo("بانک ملی ایران", "ملی", 0xFFFEF9E7),
        BankInfo("بانک ملت", "ملت", 0xFFFDECEF),
        BankInfo("بانک پاسارگاد", "پاسارگاد", 0xFFFEF9E7),
        BankInfo("بانک پارسیان", "پارسیان", 0xFFFCECEF),
        BankInfo("بانک شهر", "شهر", 0xFFFDECEF),
        BankInfo("بانک آینده", "آینده", 0xFFFBEFEA),
        BankInfo("بانک سامان", "سامان", 0xFFE1F5FE),
        BankInfo("بانک تجارت", "تجارت", 0xFFEDE7F6),
        BankInfo("بانک صادرات ایران", "صادرات", 0xFFEDE7F6),
        BankInfo("بانک سپه", "سپه", 0xFFFEF0E8),
        BankInfo("بانک اقتصاد نوین", "اقتصاد نوین", 0xFFF3E5F5),
        BankInfo("بانک انصار", "انصار", 0xFFFFF9C4),
        BankInfo("بانک سینا", "سینا", 0xFFE0F7FA),
        BankInfo("بانک کشاورزی", "کشاورزی", 0xFFFEF9E7),
        BankInfo("بانک قرض\u200cالحسنه مهر ایران", "مهر ایران", 0xFFE8F5E9),
        BankInfo("پست بانک ایران", "پست بانک", 0xFFE8F5E9),
        BankInfo("بانک صنعت و معدن", "صنعت و معدن", 0xFFFBF6EE),
        BankInfo("بانک توسعه تعاون", "توسعه تعاون", 0xFFE0F2F1),
        BankInfo("بانک کارآفرین", "کارآفرین", 0xFFE8F8ED),
        BankInfo("بانک سرمایه", "سرمایه", 0xFFEDE7F6),
        BankInfo("بانک رفاه کارگران", "رفاه", 0xFFF3E5F5),
        BankInfo("بانک حکمت ایرانیان", "حکمت ایرانیان", 0xFFE3F2FD),
        BankInfo("بانک ایران زمین", "ایران زمین", 0xFFF3E5F5),
        BankInfo("بانک گردشگری", "گردشگری", 0xFFFFEBEE),
        BankInfo("بانک قوامین", "قوامین", 0xFFE8F5E9),
        BankInfo("بانک خاورمیانه", "خاورمیانه", 0xFFFBEFEA),
        BankInfo("بانک قرض\u200cالحسنه رسالت", "رسالت", 0xFFE0F7FA),
        BankInfo("بانک مهر اقتصاد", "مهر اقتصاد", 0xFFE8F5E9),
        BankInfo("مؤسسه اعتباری ثامن الحجج", "ثامن الحجج", 0xFFE3F2FD),
        BankInfo("مؤسسه اعتباری کوثر", "کوثر", 0xFFFCECEF),
        BankInfo("مؤسسه اعتباری نور", "نور", 0xFFE1F5FE),
        BankInfo("مؤسسه اعتباری ثامن", "ثامن", 0xFFE0F2F1),
        BankInfo("مؤسسه اعتباری توسعه", "توسعه", 0xFFFCEBE6),
        BankInfo("مؤسسه اعتباری ملل", "ملل", 0xFFE3F2FD),
        BankInfo("فردا بانک", "فردا بانک", 0xFFE0F7FA),
        BankInfo("تجارت الکترونیک پارسیان (تاپ)", "تاپ", 0xFFE1F5FE),
        BankInfo("سرزمین هوشمند پاد", "پاد", 0xFFE1F5FE),
        BankInfo("بلوبانک (سامان)", "بلوبانک", 0xFFE1F5FE),
        BankInfo("بانک توسعه صادرات ایران", "توسعه صادرات", 0xFFE3F2FD),
        BankInfo("بانک مرکزی جمهوری اسلامی ایران", "بانک مرکزی", 0xFFFEF9E7),
        BankInfo("سایر بانک\u200cها", "سایر", 0xFFCCFBF1),
    )

    private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

    private val rules: List<Pair<Regex, String>> = listOf(
        rx("بلوبانک|بلو|blu") to "بلوبانک",
        rx("ملت|mellat") to "ملت",
        rx("ملی|melli") to "ملی",
        rx("مسکن|maskan") to "مسکن",
        rx("(^|[\\s(\\[،,\\-])دی($|[\\s)\\]،,\\-])|(^|\\W)day($|\\W)") to "دی",
        rx("پاسارگاد|pasargad") to "پاسارگاد",
        rx("پارسیان|parsian") to "پارسیان",
        rx("شهر(?!یور)|shahr") to "شهر",
        rx("آینده|ayandeh") to "آینده",
        rx("سامان|saman") to "سامان",
        rx("تجارت الکترونیک|تاپ|top") to "تاپ",
        rx("تجارت|tejarat") to "تجارت",
        rx("صادرات|saderat") to "صادرات",
        rx("سپه|sepah") to "سپه",
        rx("اقتصاد نوین|novin") to "اقتصاد نوین",
        rx("انصار|ansar") to "انصار",
        rx("سینا|sina") to "سینا",
        rx("کشاورزی|keshavarzi") to "کشاورزی",
        rx("مهر اقتصاد") to "مهر اقتصاد",
        rx("(?<![۰-۹0-9]\\s?)مهر(?!\\s*[۰-۹0-9])|mehr") to "مهر ایران",
        rx("پست بانک|post") to "پست بانک",
        rx("صنعت و معدن") to "صنعت و معدن",
        rx("توسعه تعاون") to "توسعه تعاون",
        rx("توسعه صادرات") to "توسعه صادرات",
    )

    private val tailRules: List<Pair<Regex, String>> = listOf(
        rx("کارآفرین|karafarin") to "کارآفرین",
        rx("سرمایه|sarmayeh") to "سرمایه",
        rx("رفاه|refah") to "رفاه",
        rx("حکمت") to "حکمت ایرانیان",
        rx("ایران زمین|iran zamin") to "ایران زمین",
        rx("گردشگری|tourism") to "گردشگری",
        rx("قوامین|ghavamin") to "قوامین",
        rx("خاورمیانه|middle east") to "خاورمیانه",
        rx("رسالت|resalat") to "رسالت",
        rx("ثامن الحجج") to "ثامن الحجج",
        rx("کوثر|kowsar") to "کوثر",
        rx("نور|noor") to "نور",
        rx("ثامن") to "ثامن",
        rx("ملل|melal") to "ملل",
        rx("فردا") to "فردا بانک",
        rx("سایر بانک‌ها|سایر") to "سایر",
        rx("پاد|pod") to "پاد",
    )

    private val developmentInstitute = rx("مؤسسه اعتباری توسعه|موسسه توسعه|توسعه")
    private val developmentExcluded = Regex("تعاون|صادرات")

    private fun byShortName(shortName: String) = banks.firstOrNull { it.shortName == shortName }

    /** `yk(name)`؛ null یعنی بانک ناشناخته. */
    fun find(name: String?): BankInfo? {
        if (name.isNullOrEmpty()) return null
        val s = name.trim().lowercase()
        rules.firstOrNull { it.first.containsMatchIn(s) }?.let { return byShortName(it.second) }
        if (developmentInstitute.containsMatchIn(s) && !developmentExcluded.containsMatchIn(s)) return byShortName("توسعه")
        tailRules.firstOrNull { it.first.containsMatchIn(s) }?.let { return byShortName(it.second) }
        return banks.firstOrNull { s.contains(it.name.lowercase()) || s.contains(it.shortName.lowercase()) }
    }
}
