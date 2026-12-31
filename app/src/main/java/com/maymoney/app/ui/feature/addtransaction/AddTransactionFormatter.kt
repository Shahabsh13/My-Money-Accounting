package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.core.format.NumberFormatPreference
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.TransactionDraftError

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

    /** سربرگ فرم سند مرکب تازه (`fe`). */
    fun compoundTitle(type: String): String = if (type == "expense") "ثبت پرداخت مرکب (چندطرفه)" else "ثبت دریافت مرکب (چندطرفه)"

    fun compoundSubtitle(type: String): String =
        if (type == "expense") "پرداخت همزمان از چند حساب به چند هزینه/طرف‌حساب با تراز خودکار" else "دریافت همزمان از چند محل به چند حساب با تراز خودکار"

    /** عنوان بخش مبدأ ([source]) یا مقصد فرم سند مرکب. */
    fun compoundSectionTitle(type: String, source: Boolean): String = when (type) {
        "expense" -> if (source) "بانک و صندوق (پرداخت از):" else "سرفصل‌های هزینه (بابت):"
        "income" -> if (source) "سرفصل‌های درآمد (بابت):" else "بانک و صندوق (واریز به):"
        else -> if (source) "حساب‌های مبدأ (از حساب):" else "حساب‌های مقصد (به حساب):"
    }

    fun legPlaceholder(type: String, source: Boolean): String = when (type) {
        "expense" -> if (source) "+ انتخاب حساب پرداخت (بانک/صندوق)..." else "+ انتخاب سرفصل هزینه..."
        "income" -> if (source) "+ انتخاب سرفصل درآمد..." else "+ انتخاب حساب واریز (بانک/صندوق)..."
        else -> if (source) "+ انتخاب حساب مبدأ..." else "+ انتخاب حساب مقصد..."
    }

    /**
     * N19 (نمونهٔ طراحی ۵، تأیید مالک ۲۰۲۶-۱۲-۳۱ ۰۹:۴۸): نوار باریک تراز سند مرکب به‌جای جعبهٔ سه‌جمعی. تراز ⇒ «سند تراز است ✓»؛ ناتراز با
     * اختلاف ⇒ «اختلاف X» و طرف بزرگ‌تر («سرفصل‌ها بیشتر»/«بانک/صندوق بیشتر»)؛ ناتراز بی اختلاف (ردیف ناقص یا هر دو جمع صفر) ⇒ همان
     * «ناتراز». [headsTotal] جمع سرفصل‌ها، [banksTotal] جمع بانک/صندوق؛ منطق تراز ([balanced]) دست نمی‌خورد.
     */
    fun compoundStrip(balanced: Boolean, headsTotal: Long, banksTotal: Long, money: (Long) -> String): Pair<String, String?> = when {
        balanced -> "سند تراز است ✓" to null
        headsTotal == banksTotal -> "ناتراز" to null
        else -> ("اختلاف " + money(kotlin.math.abs(headsTotal - banksTotal))) to (if (headsTotal > banksTotal) "سرفصل‌ها بیشتر" else "بانک/صندوق بیشتر")
    }

    fun compoundAddLabel(type: String, source: Boolean): String = when (type) {
        "expense" -> if (source) "افزودن حساب پرداخت دیگر" else "افزودن سرفصل هزینه دیگر"
        "income" -> if (source) "افزودن سرفصل درآمد دیگر" else "افزودن حساب واریز دیگر"
        else -> if (source) "افزودن حساب مبدأ دیگر" else "افزودن حساب مقصد دیگر"
    }

    /**
     * `Number(n).toLocaleString("fa-IR")`: ارقام فارسی با جداکنندهٔ هزارگان «٬» (مبالغ پنل/پنجرهٔ برگشت وجه 132/133). فاز C (C-8b2،
     * B122): با قالب ذخیره‌شده ([numberFormatRaw] = `numFormat || number_format`) جداکنندهٔ همان قالب، وگرنه «٬».
     */
    fun faLocale(value: Long, numberFormatRaw: String? = null): String {
        val grouped = NumberFormatPreference.group(kotlin.math.abs(value).toString(), NumberFormatPreference.localeSeparator(numberFormatRaw))
        return (if (value < 0) "\u2212" else "") + Numbers.toPersianDigits(grouped)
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

    /**
     * متن‌های خطای درون‌فیلد فرم WebView (067، `gt &&` زیر هر فیلد) برای خطاهای `nt` ([TransactionDraftError])؛ کلید همان فیلدی
     * است که خطا را نشان می‌دهد: `amount` (بخش مبلغ)، `party` و `wallet` (روی دکمهٔ انتخاب، 054–056)، `fee` (زیر فیلد کارمزد).
     * خطای تاریخ متن درون‌فیلد ندارد (فرم بومی تاریخ خالی ندارد).
     */
    fun inlineErrors(errors: List<TransactionDraftError>, partyLabel: String, walletLabel: String, partyName: String?, check: Boolean = false): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (e in errors) {
            when (e.field) {
                "amount" -> out["amount"] = if (check) "لطفاً مبلغ چک را وارد فرمایید." else "لطفاً مبلغ تراکنش را وارد فرمایید."
                // C-4b: بخش «مشخصات چک صیادی» (067 `gt &&` زیر هر فیلد؛ B85 بانک صادرکننده).
                "checkNumber" -> out["checkNumber"] = "شماره برگ چک الزامی است."
                "dueDate" -> out["dueDate"] = "لطفاً تاریخ سررسید چک را مشخص کنید."
                "checkBank" -> out["checkBank"] = "لطفاً حساب بانکی صاحب دسته‌چک را انتخاب فرمایید."
                "checkDepositBank" -> out["checkDepositBank"] = "لطفاً حساب واریز وجه چک را مشخص فرمایید."
                "checkIssuerBank" -> out["checkIssuerBank"] = "بانک و شعبه صادرکنندهٔ چک الزامی است."
                "party" -> out["party"] = "لطفاً $partyLabel را انتخاب کنید."
                "partyDetailed" -> out["party"] = "سرفصل «${partyName.orEmpty()}» سرفصل کلی است؛ لطفاً یکی از زیرمجموعه‌های آن را انتخاب فرمایید."
                "wallet" -> out["wallet"] = "لطفاً $walletLabel را مشخص کنید."
                "walletSame" -> out["wallet"] = "حساب مبدأ و مقصد نمی‌توانند یکسان باشند."
                "fee" -> out["fee"] = "لطفاً مبلغ کارمزد را وارد کنید."
            }
        }
        return out
    }
}
