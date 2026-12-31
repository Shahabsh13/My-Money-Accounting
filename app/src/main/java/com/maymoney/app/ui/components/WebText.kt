package com.maymoney.app.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * هم‌ترازی اندازه‌گیری و شکست خط متن Compose با WebView اندروید.
 *
 * - [Motion]: WebView (Blink روی اندروید) پهنای متن را با advanceهای خطی و بدون hinting حساب می‌کند. پیش‌فرض Compose
 *   (`TextMotion.Static`) hinting و جای‌گیری روی پیکسل را روشن می‌کند و در اندازه‌های کسری px وب (مثلاً ۱۱٫۲۵ × ۳)
 *   متن را حدود ۲٪ باریک‌تر می‌سنجد؛ پس شکست خط و جا شدن نشان‌ها با WebView فرق می‌کرد. `TextMotion.Animated`
 *   همان advanceهای خطی (برابر HarfBuzz/Blink) را می‌دهد.
 * - [blinkLineBreaks]: Blink بعد از «/» وقتی حرف یا رقم پس از آن بیاید سطر را نمی‌شکند («اکسل/CSV» با هم به سطر بعد می‌رود)،
 *   ولی شکست‌دهندهٔ خط اندروید آن‌جا می‌شکند. با WORD JOINER (U+2060، نامرئی و بی‌پهنا) همان رفتار Blink بازتولید می‌شود.
 */
object WebText {
    /** حالت رسم متن صفحه‌هایی که با WebView مقایسه می‌شوند. */
    val Motion: TextMotion = TextMotion.Animated

    private const val WORD_JOINER = '\u2060'
    private const val ZERO_WIDTH_SPACE = '\u200B'

    /** ارتفاع طبیعی سطر وزیرمتن (hhea: ascent ۲۱۰۰ + descent ۱۱۰۰ روی ۲۰۴۸ واحد) بر حسب em. */
    const val NATURAL_LINE_HEIGHT_EM = 3200f / 2048f

    /**
     * فرصت شکست خط Blink پس از «-» میان دو حرف (UAX #14: «HY ÷ AL»؛ پیش از رقم نمی‌شکند): Blink نام فایل
     * «MyMoney-GoogleDrive-Backup.json» را پس از «GoogleDrive-» می‌شکند، ولی شکست‌دهندهٔ خط اندروید در این متن آن‌جا نمی‌شکند و کل
     * نام را به سطر بعد می‌برد (بند ۷-۲، کارت درایو پشتیبان‌گیری). ZERO WIDTH SPACE (U+200B، نامرئی و بی‌پهنا) همان فرصت را می‌دهد.
     * فقط برای متن‌هایی که مرجعشان این شکست را نشان می‌دهد؛ [blinkLineBreaks] و صفحه‌های قبلی دست نخورده‌اند.
     */
    fun blinkHyphenBreaks(text: String): String {
        if ('-' !in text) return text
        val out = StringBuilder(text.length + 4)
        text.forEachIndexed { i, c ->
            out.append(c)
            if (c == '-' && i > 0 && text[i - 1].isLetter() && i + 1 < text.length && text[i + 1].isLetter()) out.append(ZERO_WIDTH_SPACE)
        }
        return out.toString()
    }

    /**
     * برچسب تاریخ نسبی لایهٔ 105 («دیروز، ۲۱ آذر ۱۴۰۵») در WebView یک span جداست که میانش نمی‌شکند و یک‌تکه به سطر بعد می‌رود؛
     * فاصله‌های درون آن با NO-BREAK SPACE (U+00A0، هم‌پهنای فاصله) همان رفتار را می‌دهد. متن غیرتاریخ بی‌تغییر می‌ماند.
     */
    fun nowrapDateLabel(text: String): String =
        if (DATE_LABEL.matches(text)) text.replace(' ', '\u00A0') else text

    private val DATE_LABEL = Regex("^[^\\s،]+، [0-9۰-۹]+ \\S+ [0-9۰-۹]{4}$")

    /** متن نمایشی با همان فرصت‌های شکست خط Blink در کنار «/»: پیوند‌دهنده فقط وقتی پس از «/» حرف یا رقم بیاید (نه فاصله، پرانتز یا پایان متن). */
    fun blinkLineBreaks(text: String): String {
        if ('/' !in text) return text
        val out = StringBuilder(text.length + 4)
        text.forEachIndexed { i, c ->
            out.append(c)
            if (c == '/' && i + 1 < text.length && text[i + 1].isLetterOrDigit()) out.append(WORD_JOINER)
        }
        return out.toString()
    }
}

/**
 * گذر میانی (تصمیم مالک ۱۴۰۵/۰۹/۲۲ — اعمال صفحه‌به‌صفحه): ابزارهای متن مشترک صفحه‌های پیش از بند ۵ (`WebText` خانه و
 * همتاهای محلی) [WebText.Motion] و [webLineBox] را فقط وقتی به کار می‌برند که صفحهٔ دربرگیرنده این مقدار را `true` بدهد؛ هر صفحه پس
 * از مقایسهٔ تصویری با مرجع موبایل آن را روشن می‌کند، پس صفحه‌های دیگری که همان ابزار را به اشتراک دارند دست نمی‌خورند.
 */
val LocalWebTextMetrics = staticCompositionLocalOf { false }

/**
 * رقم‌های جدول‌وار WebView (`font-variant-numeric: tabular-nums` روی `.font-mono` و `.hesabno-unified-number-font`؛ ۲۳۵ و ۰۶۰).
 * در صفحه‌هایی که مرجع موبایلشان نشان می‌دهد هر متن رقم‌دار جدول‌وار است (کاوش `fvn` گذر میانی: خانه، تراکنش‌ها، فرم ثبت)، صفحه این
 * را `true` می‌دهد و ابزارهای متن مشترک `tnum` وزیرمتن را روشن می‌کنند (بی آن «۷۰،۰۰۰،۰۰۰» ۱۲px/۹۰۰ ۵۱٫۶px است، با آن ۷۲٫۳px).
 * `font-feature-settings` در WebView همیشه `"calt","kern","liga"` با `!important` است؛ پس فقط `font-variant-numeric` اثر دارد.
 */
val LocalWebTabularDigits = staticCompositionLocalOf { false }

/**
 * UI-M3 (تأیید مالک ۲۰۲۶-۱۲-۳۱ ۰۴:۲۹؛ تغییر دیداری تأییدشده، سراسری): ارقام فارسی وزیرمتن با `tnum` (جدول‌وار) حدود ۴۰٪ پهن‌تر از «۰/۱»
 * طبیعی‌اند و میان رقم‌ها فاصله می‌اندازند؛ پس همهٔ مبلغ‌ها و عددها (ردیف، کارت، جمع، فرم، نمایشگر صفحه‌کلید، خانه، صورتحساب…) ارقام
 * **متناسب** دارند: `fontFeatureSettings` = این مقدار (null). [LocalWebTabularDigits] و پارامترهای `mono` دیگر رقم را جدول‌وار
 * نمی‌کنند. UI-M4 (N15، تأیید مالک ۲۰۲۶-۱۲-۳۱ ۰۵:۵۶): ترازنامهٔ آزمایشی هم متناسب است؛ هیچ استثنای «tnum» در برنامه نمانده است.
 *
 * UI-M4 (N14/B194): فاصلهٔ میان رقم‌های فارسی در خود قلم است — هر رقم «۰»…«۹» در `res/font/vazirmatn_{regular,medium,bold}.ttf`
 * ۳۱ واحد (≈۰٫۰۱۵em) فاصلهٔ کناری بیشتر در هر سو دارد ([DIGIT_SIDE_BEARING_UNITS]؛ ابزار `tools/font/space-persian-digits.py`)،
 * پس «۳۳» و «۲۳۳» در همه‌جا (متن، کادر ورود، صفحه‌کلید، سنجش‌های پهنا) جدا دیده می‌شوند، بی letterSpacing روی متن‌ها.
 */
val PROPORTIONAL_DIGITS: String? = null

/** UI-M4 (N14/B194): فاصلهٔ کناری افزوده به هر رقم فارسی قلم (واحد قلم از ۲۰۴۸). */
const val DIGIT_SIDE_BEARING_UNITS: Int = 31

/** [webLineBox] فقط وقتی [enabled]. */
fun Modifier.webLineBox(fontSizeSp: Float, lineHeightSp: Float, enabled: Boolean): Modifier =
    if (enabled) webLineBox(fontSizeSp, lineHeightSp) else this

/**
 * جعبهٔ سطر CSS برای متن وزیرمتن با `line-height` کوچک‌تر از ارتفاع طبیعی قلم (ascent + descent = ۳۲۰۰/۲۰۴۸ = ۱٫۵۶۲۵em).
 *
 * Compose (1.7) در این حالت فاصلهٔ سطرها را همان `lineHeight` می‌گذارد ولی بالای سطر اول و پایین سطر آخر را با ascent/descent
 * طبیعی قلم می‌سازد؛ پس Text به‌اندازهٔ «ارتفاع طبیعی − lineHeight» بلندتر از جعبهٔ سطر CSS است (مثلاً ۱۱٫۲۵/۱۵ ⇒ ۱۷٫۶۷ به‌جای
 * ۱۵) و متن از بالای جعبه رسم می‌شود. CSS سطر را دقیقاً `line-height` می‌گیرد و جای خالی منفی را نیمانیم بالا و پایین می‌برد
 * (half-leading). این modifier ارتفاع را n × lineHeight (n = شمار سطرها) گزارش می‌کند و متن را وسط همان جعبه می‌گذارد؛ پس هم
 * ارتفاع و هم جای خط پایهٔ هر سطر مثل WebView می‌شود. وقتی lineHeight ≥ ارتفاع طبیعی است اثری ندارد.
 *
 * فقط صفحه‌هایی که با مرجع موبایل سنجیده شده‌اند (دسترسی‌ها، سال مالی) از آن استفاده می‌کنند؛ اعمالش به بقیه پرسش صاحب پروژه است.
 */
fun Modifier.webLineBox(fontSizeSp: Float, lineHeightSp: Float): Modifier = this.layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val lineHeightPx = lineHeightSp.sp.toPx()
    val pitch = ceil(lineHeightPx)
    val natural = fontSizeSp.sp.toPx() * WebText.NATURAL_LINE_HEIGHT_EM
    val measured = placeable.height.toFloat()
    val lines = if (natural <= pitch) {
        (measured / pitch).roundToInt()
    } else {
        1 + ((measured - natural) / pitch).roundToInt()
    }.coerceAtLeast(1)
    val target = (lines * lineHeightPx).roundToInt()
    val height = target.coerceIn(constraints.minHeight, constraints.maxHeight)
    layout(placeable.width, height) {
        placeable.place(0, ((height - placeable.height) / 2f).roundToInt())
    }
}
