package com.maymoney.app.domain.usecase.settings

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.NumberFormatOption

/**
 * قواعد خالص برگهٔ «جداسازی ارقام» (فاز C، برش C-8؛ `Oq` و `Fq` در 067). **تصمیم الزام‌آور صاحب پروژه (۳، ۱۴۰۵/۰۹/۲۱):**
 * Native کاملاً ریالی است؛ بخش «۱. واحد پولی پایه» و «تبدیل مبالغ ثبت‌شده قبلی» ساخته نمی‌شوند، `hesabno:currency` خوانده/نوشته
 * نمی‌شود و فقط `hesabno:numFormat` ذخیره می‌شود. عنوان «جداسازی ارقام» (هم‌نام ردیف)، برچسب بخش بی «۲.» و پیام کوتاه بی «واحد
 * پول». پیش‌نمایش «۲۵،۰۰۰،۰۰۰ ریال» و نمونه‌ها همان متن ریالی WebView‌اند. مرجع تفاضلی: `settings/js-settings-write-fixtures.json`.
 */
object NumberFormatRules {
    const val TITLE = "جداسازی ارقام"
    const val SUBTITLE = "تنظیمات پایه‌ای نمایش مبالغ و محاسبات"
    const val PREVIEW_LABEL = "پیش‌نمایش ارقام:"
    const val SECTION = "نحوه جداسازی ۳ رقمی اعداد"
    const val CANCEL = "انصراف"
    const val SAVE = "تأیید و ذخیره"
    const val TOAST = "فرمت جداسازی ارقام با موفقیت ذخیره شد."

    /** متن‌های WebView که Native به تصمیم ۳ نمی‌سازد (فقط سند در آزمون). */
    const val WEBVIEW_TITLE = "واحد پول و جداسازی ارقام"
    const val WEBVIEW_SECTION = "۲. نحوه جداسازی ۳ رقمی اعداد"
    const val WEBVIEW_TOAST = "واحد پول و فرمت جداسازی ارقام با موفقیت ذخیره شد."

    val OPTIONS: List<NumberFormatOption> = listOf(
        NumberFormatOption("comma", "ویرگول فارسی (،)", "،"),
        NumberFormatOption("standard", "کاما انگلیسی (,)", ","),
        NumberFormatOption("space", "فاصله خالی (Space)", " "),
        NumberFormatOption("slash", "خط مورب اسلش (/)", "/"),
    )

    fun separator(id: String): String = when (id) {
        "standard" -> ","
        "space" -> " "
        "slash" -> "/"
        else -> "،"
    }

    /** پیش‌نمایش (`N()` با `c === "rial"`): ۲۵٬۰۰۰٬۰۰۰ با جداکنندهٔ قالب، ارقام فارسی و « ریال». */
    fun preview(id: String): String =
        JalaliCalendar.toPersianDigits("25000000".replace(Regex("\\B(?=(\\d{3})+(?!\\d))"), separator(id))) + " ریال"

    /** نمونهٔ زیر هر گزینه (`۵۰${k}۰۰۰${k}۰۰۰`). */
    fun sample(option: NumberFormatOption): String = "۵۰${option.separator}۰۰۰${option.separator}۰۰۰"
}
