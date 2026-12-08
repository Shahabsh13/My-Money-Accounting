package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.JalaliDate

/** متن‌های فرم ثبت سند، مثل `Uq` و ردیف تاریخ `067-inline.js`. */
object AddTransactionFormatter {
    private val months = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
    private val weekdays = listOf("شنبه", "یکشنبه", "دوشنبه", "سه\u200cشنبه", "چهارشنبه", "پنجشنبه", "جمعه")

    fun title(type: String): String = when (type) {
        "income" -> "ثبت دریافت"
        "transfer" -> "انتقال بین حساب‌ها"
        else -> "ثبت پرداخت"
    }

    fun subtitle(type: String): String = when (type) {
        "income" -> "ثبت وجوه دریافتی یا واریزی به حساب‌ها"
        "transfer" -> "جابجایی وجه میان حساب‌های خودتان (بانک به بانک/صندوق)"
        else -> "ثبت هزینه‌ها و مبالغ پرداختی"
    }

    fun submitLabel(type: String): String = when (type) {
        "income" -> "ثبت سند درآمد"
        "transfer" -> "ثبت سند انتقال"
        else -> "ثبت سند هزینه"
    }

    /** برچسب زبانهٔ نوع در بالای فرم و برچسب زبانهٔ مرکب (انتقال مرکب ندارد). */
    fun modeLabel(type: String): String = when (type) {
        "income" -> "دریافت"
        "transfer" -> "انتقال"
        else -> "پرداخت"
    }

    fun compoundLabel(type: String): String? = when (type) {
        "income" -> "دریافت مرکب"
        "expense" -> "پرداخت مرکب"
        else -> null
    }

    fun partyPlaceholder(type: String): String = if (type == "transfer") "انتخاب بانک یا صندوق..." else "انتخاب سرفصل / شخص..."

    fun documentBadge(number: Long): String = "سند #" + Numbers.toPersianDigits(number.toString())

    /** «(امروز) سه‌شنبه ۱۷ آذر ۱۴۰۵»؛ روزهای دیگر بدون «(امروز)». */
    fun dateLabel(date: JalaliDate, today: JalaliDate): String {
        val weekday = weekdays[JalaliCalendar.toGregorian(date).weekdayIndexSaturdayFirst()]
        val text = weekday + " " + Numbers.toPersianDigits(date.day.toString()) + " " + months[date.month - 1] + " " +
            Numbers.toPersianDigits(date.year.toString())
        return if (date == today) "(امروز) $text" else text
    }

    /** ارقام ورودی (فارسی/عربی/لاتین) بدون جداکننده؛ حداکثر ۱۵ رقم. */
    fun digits(input: String): String = Numbers.normalizeDigits(input).filter { it in '0'..'9' }.trimStart('0').take(15)

    /** نمایش مبلغ ورودی با جداکنندهٔ تنظیم کاربر؛ خالی برای صفر. */
    fun amount(digits: String, numberFormatRaw: String?): String =
        if (digits.isEmpty()) "" else Numbers.formatAmount(digits.toDouble(), numberFormatRaw)
}
