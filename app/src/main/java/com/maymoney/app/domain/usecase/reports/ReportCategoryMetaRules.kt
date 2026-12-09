package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.model.ReportCategoryMeta

/**
 * رنگ و آیکون ردیف تفکیک گزارش ساده؛ همان `nq(name, isExpense)` در `067-inline.js`: کلیدواژه‌های ثابت روی نام
 * lowercase و trim‌شده، وگرنه رنگ از هش نام خام (`charCodeAt` و `<<5` با سرریز ۳۲ بیتی) در `I4`. توجه: `rq` آرگومان
 * دوم را `c === "expense"` می‌دهد، پس آیکون پیش‌فرض هزینه `trending-up` و درآمد `tag` است (همان WebView).
 */
object ReportCategoryMetaRules {
    private val palette = listOf(
        "#f43f5e", "#f97316", "#84cc16", "#65a30d", "#3b82f6", "#06b6d4", "#10b981", "#eab308", "#a855f7", "#ec4899", "#6366f1", "#14b8a6", "#0ea5e9",
    )

    private class Rule(val words: List<String>, val icon: String, val color: String)

    private val rules = listOf(
        Rule(listOf("سلامت", "پزشک", "دارو", "درمان", "بیمار", "دندان"), "heart-pulse", "#f43f5e"),
        Rule(listOf("خوردنی", "خوراک", "غذا", "رستوران", "کافه", "میوه", "نان", "سوپرمارکت"), "utensils", "#f97316"),
        Rule(listOf("دیجی", "خرید", "فروشگاه", "مارکت", "پاساژ"), "shopping-bag", "#84cc16"),
        Rule(listOf("شیما", "پوشاک", "لباس", "کفش", "کیف"), "shirt", "#65a30d"),
        Rule(listOf("خونه", "خانه", "مسکن", "اجاره", "شارژ", "قبوض", "برق", "آب", "گاز"), "house", "#3b82f6"),
        Rule(listOf("خودرو", "ماشین", "بنزین", "سوخت", "تعمیر", "تاکسی", "اسنپ", "تپسی"), "car", "#06b6d4"),
        Rule(listOf("ابزار", "تجهیز", "فنی", "یراق"), "wrench", "#84cc16"),
        Rule(listOf("تفریح", "سرگرمی", "سینما", "بازی", "ورزش", "استخر"), "gamepad-2", "#eab308"),
        Rule(listOf("حقوق", "دستمزد", "پاداش", "کارانه"), "briefcase", "#10b981"),
        Rule(listOf("سرمایه", "بورس", "طلا", "ارز", "سود"), "trending-up", "#14b8a6"),
        Rule(listOf("هدیه", "کادو", "عیدی", "خیریه"), "gift", "#ec4899"),
        Rule(listOf("آموزش", "کتاب", "کلاس", "دانشگاه", "مدرسه"), "graduation-cap", "#6366f1"),
        Rule(listOf("تلفن", "اینترنت", "موبایل", "شارژ سیمکارت"), "phone", "#0ea5e9"),
        Rule(listOf("کارمزد", "بانک"), "building-2", "#a855f7"),
        Rule(listOf("نمیدونم", "سایر", "متفرقه"), "sparkles", "#84cc16"),
    )

    /** `nq(name, expenseFlag)`. */
    fun meta(name: String, expenseFlag: Boolean): ReportCategoryMeta {
        val key = jsTrim(name.lowercase())
        for (rule in rules) if (rule.words.any { key.contains(it) }) return ReportCategoryMeta(rule.icon, rule.color)
        return ReportCategoryMeta(if (expenseFlag) "trending-up" else "tag", palette[(kotlin.math.abs(hash(name)) % palette.size).toInt()])
    }

    /** `for (l…) a = t.charCodeAt(l) + ((a << 5) - a)` با عدد JS (فقط `<<` به ۳۲ بیت می‌برد). */
    fun hash(name: String): Long {
        var a = 0L
        for (c in name) a = c.code.toLong() + ((a.toInt() shl 5).toLong() - a)
        return a
    }

    private fun jsTrim(value: String): String = value.trim { it.isWhitespace() || it == '\u00A0' || it == '\uFEFF' }
}
