package com.maymoney.app.domain.usecase.exports

import com.maymoney.app.domain.model.ExportedFileSavePlan
import com.maymoney.app.domain.model.ExportedFileSaveSource
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * یاری‌گرهای مشترک خروجی‌ها و بایگانی «فایل‌های خروجی» (فاز C، C-9b؛ مرجع `067-inline.js`): ارقام فارسی (`te`)، مبلغ (`Ot` با
 * جداکنندهٔ `uk`)، برچسب حجم (`Ho`)، تاریخ ایجاد (`Zn`)، نام فایل (`Rt().replace(/\//g, "-")`)، پیام‌های `yq` و «ذخیره» (`j`).
 *
 * اصلاح‌های فقط Native: **B140** متن کاربر (نام/کد/گروه سرفصل) در HTML خروجی PDF با [html] گریز داده می‌شود (WebView خام می‌گذارد؛
 * «R&D» یا «<» HTML نامعتبر می‌سازد)؛ **B138** «ذخیره» فایل را با نام و نوع درست ذخیره می‌کند و پیام فقط پس از ذخیرهٔ موفق می‌آید
 * (رابط/میزبان)؛ **B141** حذف فقط همان قلم (داده)؛ **B142** «ذخیره»ی قلم بی محتوا ادعای ذخیره نمی‌کند ([savePlan]).
 */
object ExportFileRules {
    const val HTML_MIME = "text/html;charset=utf-8"
    const val JSON_MIME = "application/json"
    const val CURRENCY = "ریال"
    const val CLEARED = "تمام فایل‌های خروجی پاک شدند."

    private val months = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")

    /** `te`: هر رقم لاتین ⇒ فارسی. */
    fun te(value: String?): String = buildString {
        for (c in value.orEmpty()) append(if (c in '0'..'9') '۰' + (c - '0') else c)
    }

    /** `uk`: جداکنندهٔ هزارگان. */
    fun separator(format: String?): String = when (format) {
        "slash" -> "/"
        "space" -> " "
        "standard" -> ","
        else -> "،"
    }

    /** `Ot(String(n))`: منفی ⇒ «» (رفتار WebView)، وگرنه ارقام گروه‌بندی‌شدهٔ فارسی. */
    fun ot(value: Long, format: String?): String {
        if (value < 0) return ""
        val digits = value.toString()
        val sep = separator(format)
        val sb = StringBuilder()
        val first = digits.length % 3
        if (first > 0) sb.append(digits, 0, first)
        var i = first
        while (i < digits.length) {
            if (sb.isNotEmpty()) sb.append(sep)
            sb.append(digits, i, i + 3)
            i += 3
        }
        return te(sb.toString())
    }

    /** `Ot(String(x))` برای مقدار خام (رشته/عدد JS): `St` (رقم فارسی ⇒ لاتین، حذف «٬» و «,»)، هر «-»/«−» ⇒ «»، فقط رقم‌ها، گروه‌بندی. */
    fun otText(raw: String?, format: String?): String {
        if (raw == null) return ""
        val r = buildString { for (c in raw) when (c) { in '۰'..'۹' -> append('0' + (c - '۰')); '٬', ',' -> {} ; else -> append(c) } }
        if ('-' in r || '−' in r) return ""
        val digits = r.filter { it in '0'..'9' }
        if (digits.isEmpty()) return ""
        val sep = separator(format)
        val first = digits.length % 3
        val sb = StringBuilder()
        if (first > 0) sb.append(digits, 0, first)
        var i = first
        while (i < digits.length) {
            if (sb.isNotEmpty()) sb.append(sep)
            sb.append(digits, i, i + 3)
            i += 3
        }
        return te(sb.toString())
    }

    /** `Ho`: «N بایت»، «N.N کیلوبایت»، «N.N مگابایت» (`toFixed(1)`؛ ممیز «.»). */
    fun sizeLabel(bytes: Long): String = when {
        bytes < 1024 -> "${te(bytes.toString())} بایت"
        bytes < 1024L * 1024 -> "${te(fixed1(bytes / 1024.0))} کیلوبایت"
        else -> "${te(fixed1(bytes / (1024.0 * 1024.0)))} مگابایت"
    }

    /** `Number.prototype.toFixed(1)` (گرد کردن مقدار دقیق دودویی نیم‌به‌بالا). */
    private fun fixed1(v: Double): String = BigDecimal(v).setScale(1, RoundingMode.HALF_UP).toPlainString()

    /** `Zn()`: `Intl.DateTimeFormat("fa-IR", {dateStyle: "medium", timeStyle: "short"})`، مثلاً «۸ دی ۱۴۰۵، ۹:۰۵». */
    fun createdAt(year: Int, month: Int, day: Int, hour: Int, minute: Int): String =
        "${te(day.toString())} ${months[month - 1]} ${te(year.toString())}، ${te(hour.toString())}:${te(minute.toString().padStart(2, '0'))}"

    /** `Rt().replace(/\//g, "-")`. */
    fun fileDate(today: String): String = today.replace('/', '-')

    /** شناسهٔ رکورد `exp-${Date.now()}`. */
    fun id(timestamp: Long): String = "exp-$timestamp"

    /** B140: گریز HTML متن کاربر. */
    fun html(value: String?): String = buildString {
        for (c in value ?: "undefined") when (c) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&#39;")
            else -> append(c)
        }
    }

    /** پیام حذف یک قلم (`N`): «فایل «عنوان» از بایگانی خروجی‌ها حذف شد.». */
    fun deleted(title: String?): String = "فایل «${title ?: "undefined"}» از بایگانی خروجی‌ها حذف شد."

    /**
     * «ذخیره» (`j`): HTML ⇒ همان متن با نام فایل و پیام «… مجدداً دانلود شد.»؛ جدول ⇒ JSON با نام `.xlsx` ⇒ `.json` (نخستین رخداد) و پیام
     * «… آماده ذخیره‌سازی شد.»؛ وگرنه (محتوا با سقف `Vo` — HTML بلندتر از ۲۵۰۰۰ نویسه — یا در رکورد قدیمی نیست) بی فایل:
     * WebView ([webView]) پیام دروغ «… در حافظه دستگاه شما ذخیره شد.» می‌دهد؛ Native پیام راست [unavailable] (B142، تصمیم مالک
     * ۲۰۲۶-۱۲-۲۹ ساعت ۱۲:۲۹).
     */
    fun savePlan(source: ExportedFileSaveSource, webView: Boolean = false): ExportedFileSavePlan = when {
        !source.contentHtml.isNullOrEmpty() ->
            ExportedFileSavePlan(source.filename, HTML_MIME, source.contentHtml.encodeToByteArray(), "فایل «${source.filename}» مجدداً دانلود شد.")
        source.tableJson != null ->
            ExportedFileSavePlan(source.filename.replaceFirst(".xlsx", ".json"), JSON_MIME, source.tableJson.encodeToByteArray(), "فایل «${source.filename}» آماده ذخیره‌سازی شد.")
        webView -> ExportedFileSavePlan(null, null, null, "فایل «${source.filename}» در حافظه دستگاه شما ذخیره شد.")
        else -> ExportedFileSavePlan(null, null, null, unavailable(source.filename))
    }

    /** B142: پیام Native وقتی محتوای فایل در بایگانی نیست (هیچ فایلی ذخیره نمی‌شود). */
    fun unavailable(filename: String): String = "محتوای فایل «$filename» در بایگانی موجود نیست؛ هیچ فایلی ذخیره نشد."
}
