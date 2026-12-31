package com.maymoney.app.ui.feature.reports

import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.home.HomePalette
import com.maymoney.app.ui.feature.home.LocalAmountStyling
import com.maymoney.app.ui.feature.home.LocalHomePalette
import com.maymoney.app.ui.feature.home.RowTag
import com.maymoney.app.ui.feature.home.RowTagKind
import com.maymoney.app.ui.feature.home.RowTagsLine
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.feature.home.homeCard
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * UI-M3 (نمونهٔ طراحی ۳؛ تأیید مالک ۲۰۲۶-۱۲-۳۱ ساعت ۰۴:۲۵؛ بیرون از هم‌ارزی WebView، فقط ظاهر، بی هیچ تغییری در منطق حسابداری):
 * ردیف‌های صورتحساب (صورتحساب بانک/صندوق خانه و «گزارش صورتحساب») به زبان طراحی خانه (UI-M2):
 * - گروه‌بندی بر پایهٔ تاریخ: تاریخ یک بار در سربرگ روز (با روز هفته) که **چسبان** است (`stickyHeader`): هنگام پیمایش ردیف‌های همان روز
 *   بالای فهرست می‌ماند و سربرگ روز بعد آن را نرم بالا می‌راند.
 * - ردیف‌های هر روز درون یک کارت سفید/سطح با سایهٔ نرم ([homeCard]) و جداکنندهٔ نازک؛ هر ردیف فشرده: چیپ آیکون + نام طرف حساب و
 *   زیر آن توضیحات خاکستری تک‌سطری (لمس خود توضیحات ⇒ متن کامل، لمس دوباره ⇒ کوتاه)؛ سمت مقابل مبلغ رنگی و زیر آن ماندهٔ لحظه‌ای کم‌رنگ.
 * - «ریال» کوچک‌تر/کم‌رنگ‌تر از عدد، رقم‌های هم‌عرض، صفر کم‌رنگ ([LocalAmountStyling])؛ رنگ‌ها از [HomePalette] در هر دو تم.
 * ترتیب ردیف‌ها، لمس ردیف (ویرایش/جزئیات)، چیدمان، خروجی و فیلترها همان قبل است؛ فقط چیدمان دیداری عوض شده است.
 */
internal data class StatementDay(val dateText: String, val weekday: String?, val rows: List<StatementRowUi>)

internal object StatementDays {
    private val WEEKDAYS = listOf("شنبه", "یکشنبه", "دوشنبه", "سه\u200cشنبه", "چهارشنبه", "پنجشنبه", "جمعه")

    /** ردیف‌های پشت‌سرهم با یک تاریخ یک گروه‌اند؛ ترتیب ردیف‌ها و گروه‌ها همان ترتیب ورودی (چیدمان صفحه) است. */
    fun group(rows: List<StatementRowUi>): List<StatementDay> {
        val days = mutableListOf<StatementDay>()
        var current = mutableListOf<StatementRowUi>()
        var date: String? = null
        rows.forEach { r ->
            if (date != null && r.dateText != date) {
                days += StatementDay(date!!, weekday(date!!), current)
                current = mutableListOf()
            }
            date = r.dateText
            current += r
        }
        date?.let { days += StatementDay(it, weekday(it), current) }
        return days
    }

    /** روز هفتهٔ «۱۴۰۵/۰۶/۱۵» (رقم فارسی یا لاتین)؛ تاریخ نامعتبر ⇒ null. */
    fun weekday(dateText: String): String? {
        val latin = dateText.map { if (it in '۰'..'۹') '0' + (it - '۰') else it }.joinToString("")
        val parts = latin.trim().split('/')
        if (parts.size != 3) return null
        val (y, m, d) = parts.map { it.toIntOrNull() ?: return null }
        if (m !in 1..12 || d !in 1..31 || y < 1) return null
        return runCatching { WEEKDAYS[JalaliCalendar.toGregorian(JalaliDate(y, m, d)).weekdayIndexSaturdayFirst()] }.getOrNull()
    }
}

/** رنگ‌های فهرست روزها در دو تم (D8)؛ سطح کارت و سایه از [HomePalette]. */
internal class StatementListColors(val home: HomePalette) {
    private fun c(dark: Long, light: Long) = Color(if (home.isLight) light else dark)
    val name = home.TextPrimary
    val notes = c(0xFF8A97A8, 0xFF6B7886)
    val running = c(0xFF7C8898, 0xFF7A8794)
    val divider = c(0x14FFFFFF, 0x140F2A3A)
    val headerText = c(0xFFE2E8F0, 0xFF26343E)
    val headerMuted = c(0xFF8A97A8, 0xFF6B7886)
    val headerPill = c(0xFF1E242D, 0xFFFFFFFF)
    val headerPillShadow = c(0x00000000, 0x1F0F2A3A)
    val emerald = home.Emerald.amount
    val rose = home.Rose.amount
    val muted = home.TextMuted
    val amber = home.Amber.icon
    val reversalTint = home.Amber.solid.copy(alpha = if (home.isLight) 0.07f else 0.09f)
    fun tone(tone: String): Color = when (tone) { "emerald" -> emerald; "rose" -> rose; else -> muted }
    fun chipTint(tone: String): Color = when (tone) { "emerald" -> home.Emerald.icon; "rose" -> home.Rose.icon; else -> home.Sky.icon }
}

/** سربرگ‌های چسبان روزها + کارت ردیف‌های هر روز را به [LazyListScope] می‌افزاید. [page] زمینهٔ سربرگ چسبان (همان زمینهٔ صفحه). */
@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.statementDays(
    days: List<StatementDay>,
    themeRaw: String?,
    page: Color,
    horizontal: androidx.compose.ui.unit.Dp,
    /** لمس ردیف (ترتیب سند)؛ null ⇒ ردیف لمس ندارد (مثل جزئیات «اعضای خانواده و پروژه‌ها» در WebView). */
    onRow: ((Int) -> Unit)?,
    /** UI-M4: پیشوند کلید ردیف‌ها وقتی دو فهرست روز در یک `LazyColumn` هستند. */
    keyPrefix: String = "day",
    /** لمس توضیحات ⇒ متن کامل (صورتحساب‌ها)؛ false ⇒ لمس توضیحات همان لمس ردیف است (ریز سرفصل: باز کردن سند). */
    notesToggle: Boolean = true,
) {
    days.forEachIndexed { index, day ->
        stickyHeader(key = "$keyPrefix-h-$index-${day.dateText}", contentType = "statement-day-header") {
            StatementThemed(themeRaw) { DayHeader(day, page, horizontal) }
        }
        item(key = "$keyPrefix-c-$index-${day.dateText}", contentType = "statement-day-card") {
            StatementThemed(themeRaw) { DayCard(day, horizontal, onRow, notesToggle) }
        }
    }
}

@Composable
internal fun StatementThemed(themeRaw: String?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalHomePalette provides HomePalette.forTheme(themeRaw), LocalAmountStyling provides true) { content() }
}

/** برچسب آزمون سربرگ روز. */
internal const val DAY_HEADER_TAG = "statement-day-header"

@Composable
private fun DayHeader(day: StatementDay, page: Color, horizontal: androidx.compose.ui.unit.Dp) {
    val k = StatementListColors(LocalHomePalette.current)
    Box(
        Modifier.fillMaxWidth().background(page).padding(horizontal = horizontal).padding(top = 6.dp, bottom = 5.dp).testTag(DAY_HEADER_TAG)
            .semantics { contentDescription = "تاریخ ${day.dateText}" },
    ) {
        Row(
            Modifier.homeCard(RoundedCornerShape(50), elevationScale = 0.6f).padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Calendar, 12.dp, k.headerMuted)
            Spacer(Modifier.width(5.dp))
            WebText(day.dateText, 11.25f, k.headerText, FontWeight.Bold, lineHeight = 15f, mono = true)
            day.weekday?.let {
                Spacer(Modifier.width(5.dp))
                WebText("· $it", 10.5f, k.headerMuted, FontWeight.Medium, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun DayCard(day: StatementDay, horizontal: androidx.compose.ui.unit.Dp, onRow: ((Int) -> Unit)?, notesToggle: Boolean = true) {
    val k = StatementListColors(LocalHomePalette.current)
    Column(Modifier.padding(horizontal = horizontal).padding(bottom = 4.dp).fillMaxWidth().homeCard(RoundedCornerShape(16.dp))) {
        day.rows.forEachIndexed { i, r ->
            if (i > 0) Box(Modifier.padding(start = 52.dp, end = 12.dp).fillMaxWidth().height(1.dp).background(k.divider))
            CompactRow(r, k, onRow?.let { tap -> { tap(r.position) } }, notesToggle)
        }
    }
}

/**
 * ردیف فشردهٔ صورتحساب (حدود ۴۸dp بی توضیحات / ۶۲dp با توضیحات؛ پیش‌تر ۷۷ تا ۱۳۷dp). UI-M4 (N18، تأیید مالک ۲۰۲۶-۱۲-۳۱): سطر ۱ نام
 * طرف حساب، سطر ۲ توضیحات خاکستری تک‌سطری (لمس ⇒ کامل)، سطر ۳ برچسب‌ها (پروژه/عضو/چک/اصلاحیه) در خط خودشان که اگر جا نشوند افقی
 * پیمایش می‌شوند (پیش‌تر توضیحات و چیپ‌ها یک سطر نشکن مشترک داشتند و چیپ‌ها توضیحات را می‌فشردند یا بیرون می‌زدند). [onClick] null ⇒
 * ردیف لمس ندارد. [CompactRow] با ماندهٔ خالی (`runningText` = "") سطر مانده را نمی‌کشد (ریز سرفصل، جزئیات اعضا/پروژه‌ها).
 */
@Composable
internal fun CompactRow(r: StatementRowUi, k: StatementListColors, onClick: (() -> Unit)?, notesToggle: Boolean = true) {
    var expanded by rememberSaveable(r.key) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().then(if (r.reversal) Modifier.background(k.reversalTint) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).testTag("statement-row").padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(k.chipTint(r.amountTone).copy(alpha = k.home.IconChipAlpha)), contentAlignment = Alignment.Center) {
            PartyLogo(r.partyLogo, r.partyIcon)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            WebText(r.partyName, 11.25f, k.name, FontWeight.Bold, lineHeight = 16.5f, overflow = TextOverflow.Ellipsis)
            val notes = r.notes
            if (notes != null) {
                Spacer(Modifier.height(1.dp))
                val toggle = if (!notesToggle) Modifier else Modifier.clickable { expanded = !expanded }.semantics { contentDescription = if (expanded) "کوتاه کردن توضیحات" else "نمایش کامل توضیحات" }
                Box(Modifier.then(toggle).testTag("statement-row-notes")) {
                    Text(
                        notes,
                        maxLines = if (expanded) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontFamily = Vazirmatn, fontSize = 10.sp, lineHeight = 15.sp, color = k.notes, fontWeight = k.home.InheritedWeight, textDirection = TextDirection.Rtl),
                    )
                }
            }
            if (r.chips.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                RowTagsLine(r.chips.map(::statementTag))
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (r.invalidAmount) WebText("⚠", 11.25f, k.amber, FontWeight.Black, lineHeight = 15f, modifier = Modifier.semantics { contentDescription = INVALID_AMOUNT_LABEL })
                WebText(r.amountText, 12f, k.tone(r.amountTone), FontWeight.Bold, lineHeight = 16.5f, mono = true)
            }
            if (r.runningText.isNotEmpty()) {
                Spacer(Modifier.height(1.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WebText(r.runningText, 9.75f, k.running, FontWeight.Medium, lineHeight = 14f, mono = true)
                    r.natureText?.let {
                        Spacer(Modifier.width(3.dp))
                        NatureMark(it, r.natureTone, k)
                    }
                }
            }
        }
    }
}

/**
 * UI-M4 (N18): برچسب صورتحساب ⇒ چیپ خط برچسب‌ها. پیشوندهای «پروژه:» و «عضو خانواده:» جایشان را به آیکون پوشه/افراد می‌دهند (متن کامل
 * در توضیح دسترس‌پذیری می‌ماند).
 */
internal fun statementTag(c: StatementChipUi): RowTag = when (c.kind) {
    "project" -> RowTag(RowTagKind.Project, c.text.removePrefix("پروژه:").trim(), c.text)
    "family" -> RowTag(RowTagKind.Family, c.text.removePrefix("عضو خانواده:").trim(), c.text)
    "reversal" -> RowTag(RowTagKind.Reversal, c.text)
    else -> RowTag(RowTagKind.Check, c.text)
}

@Composable
private fun PartyLogo(bytes: ByteArray?, fallback: String) {
    val bitmap = remember(bytes) { bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    if (bitmap != null) Image(bitmap, null, Modifier.size(22.dp).clip(CircleShape), contentScale = ContentScale.Fit)
    else WebText(fallback, 14.25f, Color.Unspecified, lineHeight = 18f)
}

/** «بد/بس» کنار مانده: نشان کوچک بی حاشیه. */
@Composable
private fun NatureMark(text: String, tone: String, k: StatementListColors) {
    val color = when (tone) { "bed" -> k.emerald; "bes" -> k.rose; else -> k.muted }
    Box(Modifier.clip(RoundedCornerShape(4.dp)).background(color.copy(alpha = 0.12f)).padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
        WebText(text, 8.5f, color, FontWeight.Bold, lineHeight = 12f)
    }
}

/** ابتدای دوره به همان زبان طراحی: کارت سطح با «ابتدای دوره / انتقال از دوره قبل» و مبلغ و مانده. */
@Composable
internal fun OpeningRowCard(o: StatementOpeningUi, themeRaw: String?, horizontal: androidx.compose.ui.unit.Dp) {
    StatementThemed(themeRaw) {
        val k = StatementListColors(LocalHomePalette.current)
        Row(
            Modifier.padding(horizontal = horizontal).padding(vertical = 4.dp).fillMaxWidth().homeCard(RoundedCornerShape(16.dp))
                .semantics { contentDescription = "مانده اولیه و افتتاحیه حساب" }.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(k.home.Sky.icon.copy(alpha = k.home.IconChipAlpha)), contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.Layers, 16.dp, k.home.Sky.icon)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                WebText("ابتدای دوره", 11.25f, k.name, FontWeight.Bold, lineHeight = 16.5f)
                WebText("انتقال از دوره قبل", 10f, k.notes, k.home.InheritedWeight, lineHeight = 15f)
            }
            Column(horizontalAlignment = Alignment.End) {
                WebText(o.amountText, 12f, k.tone(o.amountTone), FontWeight.Bold, lineHeight = 16.5f, mono = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WebText(o.runningText, 9.75f, k.running, FontWeight.Medium, lineHeight = 14f, mono = true)
                    o.natureText?.let {
                        Spacer(Modifier.width(3.dp))
                        NatureMark(it, o.natureTone, k)
                    }
                }
            }
        }
    }
}

/** راهنمای ستون‌ها به‌جای سه ستون «تاریخ / مبلغ گردش / مانده لحظه‌ای»: تاریخ در سربرگ روز، طرف حساب راست، مبلغ و مانده چپ. */
@Composable
internal fun StatementColumnsLegend(themeRaw: String?, modifier: Modifier = Modifier) {
    StatementThemed(themeRaw) {
        val k = StatementListColors(LocalHomePalette.current)
        Row(modifier.fillMaxWidth().semantics { contentDescription = "تاریخ، طرف حساب، مبلغ گردش و مانده لحظه‌ای" }, verticalAlignment = Alignment.CenterVertically) {
            WebText("تاریخ و طرف حساب", 10f, k.headerMuted, FontWeight.Bold, lineHeight = 15f)
            Spacer(Modifier.weight(1f))
            WebText("مبلغ گردش / مانده لحظه‌ای", 10f, k.headerMuted, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

/**
 * B191 (UI-M3، بند ۳): مبلغ تک‌سطری که اگر در عرض جا نشود اندازه‌اش کوچک می‌شود (تا [minSizePx])، تا هیچ رقمی بریده نشود
 * (پیش‌تر «۱,۹۳۶,۷۱۸,۵۴۰ ریال» در سطر جمع صورتحساب بانک بریده می‌شد).
 */
@Composable
internal fun FitAmountText(text: String, sizePx: Float, color: Color, weight: FontWeight, lineHeight: Float, minSizePx: Float = 7.5f, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val maxPx = constraints.maxWidth
        val size = if (maxPx <= 0) sizePx else fitSizeFor({ s ->
            measurer.measure(
                text,
                TextStyle(fontFamily = Vazirmatn, fontWeight = weight, fontSize = s.sp, fontFeatureSettings = PROPORTIONAL_DIGITS),
                softWrap = false, maxLines = 1, density = density,
            ).size.width
        }, maxPx - maxPx / 32, sizePx, minSizePx)
        WebText(text, size, color, weight, lineHeight = lineHeight, mono = true, modifier = Modifier.testTag(FIT_AMOUNT_TAG))
    }
}

/** برچسب آزمون مبلغ‌های جاشونده. */
internal const val FIT_AMOUNT_TAG = "fit-amount"

/** اندازهٔ قلم مبلغی که [FitAmountText] برای [text] در عرض [widthPx] برمی‌گزیند (برای آزمون). */
internal fun fitSizeFor(measure: (Float) -> Int, widthPx: Int, sizePx: Float, minSizePx: Float = 7.5f): Float {
    var size = sizePx
    while (size > minSizePx && measure(size) > widthPx) size -= 0.25f
    return size
}
