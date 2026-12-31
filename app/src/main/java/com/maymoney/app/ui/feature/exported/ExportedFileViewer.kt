package com.maymoney.app.ui.feature.exported

import com.maymoney.app.ui.feature.home.softCard
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.ExportedHtmlCell
import com.maymoney.app.domain.model.ExportedHtmlMeta
import com.maymoney.app.domain.model.ExportedHtmlReport
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.fiscal.FT
import com.maymoney.app.ui.feature.fiscal.fiscalBox
import com.maymoney.app.ui.feature.fiscal.fiscalStyle
import com.maymoney.app.ui.feature.fiscal.fiscalTap

/**
 * نمایشگر تمام‌صفحهٔ یک خروجی (`yq`، `max-w-3xl` روی ۳۹۳px): سربرگ (کاشی، عنوان، «تاریخ ایجاد: … · حجم: …»، «ذخیره فایل»
 * فقط ظاهر، بستن)، خلاصهٔ دوستونی `summaryStats` (لوگوی 069 کنار «بانک X»)، سپس گزارش HTML ساده‌شدهٔ بومی (کارت سفید) یا جدول
 * `tableData` با اسکرول افقی، یا پیام «اطلاعات خام…»؛ پانویس «نام فایل: …» با نام واقعی فایل.
 */
@Composable
internal fun ExportedFileViewer(item: ExportedFileUi, p: ExportedFilesPalette, onClose: () -> Unit, onSave: () -> Unit) {
    Column(Modifier.fillMaxSize().background(p.Window).fiscalTap {}) {
        Row(
            Modifier.fillMaxWidth().height(79.8.dp).exportedBottomLine(p.Line).padding(horizontal = 18.75.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(width = 29.75.dp, height = 33.75.dp).fiscalBox(
                    if (item.excel) p.TileExcelBg else p.TilePdfBg, if (item.excel) p.TileExcelBorder else p.TilePdfBorder, RoundedCornerShape(11.25.dp),
                ),
                Alignment.Center,
            ) { LucideIcon(if (item.excel) Lucide.FileSpreadsheet else Lucide.FileText, 18.dp, if (item.excel) p.Excel else p.RoseIcon) }
            Spacer(Modifier.width(11.25.dp))
            Column(Modifier.weight(1f)) {
                FT(item.title, 13.125f, p.Title, FontWeight.Bold, 18.75f)
                FT("تاریخ ایجاد: ${item.createdAt} · حجم: ${item.size}", 10f, p.SubText, p.Normal, 15f, maxLines = 2, mono = true)
            }
            Spacer(Modifier.width(7.5.dp))
            Row(
                Modifier.height(41.25.dp).fiscalBox(p.SaveFileBg, null, RoundedCornerShape(11.25.dp))
                    .semantics { contentDescription = "ذخیره فایل" }.fiscalTap(onSave).padding(horizontal = 11.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Download, 14.dp, Color.White)
                Spacer(Modifier.width(5.625.dp))
                FT("ذخیره فایل", 11.25f, Color.White, FontWeight.Bold, 15f, maxLines = 2, modifier = Modifier.width(42.dp), align = TextAlign.Center)
            }
            Spacer(Modifier.width(7.5.dp))
            Box(
                Modifier.size(width = 25.25.dp, height = 30.dp).fiscalBox(p.CloseBg, null, RoundedCornerShape(11.25.dp))
                    .semantics { contentDescription = "بستن نمایشگر" }.fiscalTap(onClose),
                Alignment.Center,
            ) { LucideIcon(Lucide.X, 16.dp, p.CloseIcon) }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(15.dp)) {
            if (item.summary.isNotEmpty()) {
                Summary(item, p)
                Spacer(Modifier.height(15.dp))
            }
            val report = item.report
            when {
                report != null -> HtmlReport(report, item.reportDates, p)
                item.headers.isNotEmpty() && item.tableRows.isNotEmpty() -> DataTable(item, p)
                else -> FT(
                    "اطلاعات خام این فایل برای دانلود آماده است. روی دکمه «ذخیره فایل» کلیک کنید.",
                    11.25f, p.SubText, p.Normal, 15f, maxLines = 3, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp),
                )
            }
        }
        Box(
            Modifier.fillMaxWidth().height(38.5.dp).background(p.Window).exportedTopLine(p.Line).padding(horizontal = 18.75.dp),
            Alignment.CenterStart,
        ) { FT("نام فایل: ${item.filename}", 11.25f, p.Footer, p.Normal, 15f) }
    }
}

@Composable
private fun Summary(item: ExportedFileUi, p: ExportedFilesPalette) {
    Column(
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.SummaryBg).padding(12.25.dp),
        verticalArrangement = Arrangement.spacedBy(7.5.dp),
    ) {
        item.summary.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                pair.forEach { (label, value, logo) ->
                    Column(Modifier.weight(1f)) {
                        // برچسب inline در جعبهٔ سطر ۱۵px والد (`space-y-0.5` با مقدار ۱۸px نشان بانک ⇒ خانه ۳۳ و ۳۰ مثل مرجع).
                        FT("$label:", 10.5f, p.SummaryLabel, p.Normal, 14f, modifier = Modifier.height(15.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (logo != null) {
                                BankMark(logo, value, p)
                                Spacer(Modifier.width(4.dp))
                            }
                            FT(value, 11.25f, p.SummaryValue, FontWeight.Bold, 15f, mono = true)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BankMark(logo: ByteArray, label: String, p: ExportedFilesPalette) {
    val bitmap = remember(logo) { BitmapFactory.decodeByteArray(logo, 0, logo.size)?.asImageBitmap() }
    val shape = RoundedCornerShape(6.dp)
    Box(Modifier.size(18.dp).clip(shape).background(p.BankMarkBg).border(1.dp, p.BankMarkBorder, shape).padding(3.dp)) {
        if (bitmap != null) Image(bitmap, label, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}

/** جدول `tableData` (`whitespace-nowrap`، پهنای ستون = بلندترین سلول) با اسکرول افقی از راست. */
@Composable
private fun DataTable(item: ExportedFileUi, p: ExportedFilesPalette) {
    Box(Modifier.fillMaxWidth().fiscalBox(p.TableBg, p.TableBorder, RoundedCornerShape(15.dp)).padding(1.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            item.headers.indices.forEach { c ->
                Column(Modifier.width(IntrinsicSize.Max)) {
                    Box(Modifier.fillMaxWidth().height(34.3.dp).background(p.TheadBg).exportedBottomLine(p.TheadLine).padding(horizontal = 9.375.dp), Alignment.CenterStart) {
                        FT(item.headers[c], 11.25f, p.Th, FontWeight.Bold, 15f)
                    }
                    item.tableRows.forEachIndexed { r, row ->
                        Box(
                            Modifier.fillMaxWidth().height(34.5.dp).then(if (r < item.tableRows.size - 1) Modifier.exportedBottomLine(p.RowLine) else Modifier)
                                .padding(horizontal = 9.375.dp),
                            Alignment.CenterStart,
                        ) { FT(row.getOrElse(c) { "" }, 11.25f, p.Td, p.Normal, 15f, mono = true) }
                    }
                }
            }
        }
    }
}

/**
 * گزارش HTML بومی (کارت سفید با رنگ‌های CSS خود گزارش؛ `W$` صورتحساب، `K$` مانده‌ها، `Y$` ترازنامهٔ آزمایشی): عنوان به رنگ `.title`،
 * زیرعنوان (تاریخ با برچسب 105 به رنگ لایهٔ ارقام [ExportedFilesPalette.HtmlDate])، خط `.header`، کادر اطلاعات اگر هست، جدول با
 * اسکرول افقی (تصمیم مالک ۲۰۲۶-۱۲-۱۵ شمارهٔ ۵: بریده نمی‌شود؛ ستون‌ها بی شکست سطر، پهنای هر ستون = بلندترین خانه، کمتر از کادر ⇒
 * کشیده تا پهنای کادر مثل `min-width: 100%`)، کادر جمع‌ها و پانویس. HTML اجرا نمی‌شود؛ فقط متن و سبک از [ExportedHtmlReport].
 */
@Composable
private fun HtmlReport(r: ExportedHtmlReport, dates: Set<String>, p: ExportedFilesPalette) {
    // جعبه‌های سطر از computed style مرجع `exported-{html,new-trial-html,new-balances-html}-*.txt`: h1 ۱۸/۲۴، زیرعنوان ۱۲/۱۶،
    // meta-box ۱۱/۱۴٫۶۷، پانویس ۱۰/۱۳٫۳۳.
    val accent = r.accentColor?.let { Color(it) } ?: ExportedFilesPalette.ReportGreen
    Column(Modifier.fillMaxWidth().fiscalBox(Color.White, p.HtmlBorder, RoundedCornerShape(15.dp)).padding(16.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            FT(r.title, 18f, r.titleColor?.let { Color(it) } ?: ExportedFilesPalette.ReportGreen, FontWeight.Bold, 24f, align = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildAnnotatedString {
                    appendDated(r.subtitle, dates, p.HtmlDate)
                    if (r.subtitleStrong.isNotEmpty()) {
                        append(" ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(r.subtitleStrong) }
                    }
                },
                modifier = Modifier.webLineBox(12f, 16f),
                style = fiscalStyle(12f, ExportedFilesPalette.ReportSub, FontWeight.Normal, 16f, align = TextAlign.Center),
            )
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(accent))
        }
        Spacer(Modifier.height(16.dp))
        if (r.meta.isNotEmpty()) {
            MetaBox(r.meta, dates, p, ExportedFilesPalette.ReportMeta, null)
            Spacer(Modifier.height(16.dp))
        }
        HtmlTable(r, accent)
        if (r.totals.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            MetaBox(r.totals, dates, p, ExportedFilesPalette.ReportTotalsBg, ExportedFilesPalette.ReportTotalsBorder, highlightLast = true)
        }
        // `table { margin-bottom: 16px }` و `.footer { margin-top: 24px }` بی کادر جمع روی هم می‌افتند (۲۴، نه ۱۶)؛ مرجع
        // `exported-new-{balances,trial}-html`: پایین جدول ← مرکز پانویس ۳۹٫۷ (پیش از این ۸dp کمتر).
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth().background(Color.White).padding(top = 0.dp)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(ExportedFilesPalette.ReportTdBorder))
        }
        Spacer(Modifier.height(8.dp))
        FT(r.footer, 10f, ExportedFilesPalette.ReportFooter, FontWeight.Normal, 13.333f, maxLines = 2, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** متن با برچسب‌های تاریخ 105 ([dates]) به رنگ [dateColor] (لایهٔ ارقام WebView روی تاریخ‌ها). */
private fun androidx.compose.ui.text.AnnotatedString.Builder.appendDated(text: String, dates: Set<String>, dateColor: Color) {
    var rest = text
    while (rest.isNotEmpty()) {
        val hit = dates.mapNotNull { d -> rest.indexOf(d).takeIf { it >= 0 }?.let { it to d } }.minByOrNull { it.first }
        if (hit == null) { append(rest); return }
        append(rest.substring(0, hit.first))
        withStyle(SpanStyle(color = dateColor)) { append(hit.second) }
        rest = rest.substring(hit.first + hit.second.length)
    }
}

private const val TH_H = 32f
private const val TD_H = 30f

/** جدول گزارش: سرستون‌ها روی شبکه، ردیف‌ها با `colspan`، پهنای ستون‌ها از اندازهٔ متن (`whitespace-nowrap` بومی) با اسکرول افقی. */
@Composable
private fun HtmlTable(r: ExportedHtmlReport, accent: Color) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val grid = remember(r) { ExportedHtmlHeaderGrid(r.headerRows) }
    val columns = maxOf(grid.columns, r.rows.maxOfOrNull { row -> row.sumOf { it.colspan } } ?: 0)
    if (columns == 0) return
    fun style(cell: ExportedHtmlCell, header: Boolean) = fiscalStyle(
        11f, cell.color?.let { Color(it) } ?: ExportedFilesPalette.ReportText, if (cell.bold || header) FontWeight.Bold else FontWeight.Normal, 16.5f, mono = cell.mono,
    )
    fun need(cell: ExportedHtmlCell, header: Boolean): Float = with(density) {
        measurer.measure(cell.text, style(cell, header), softWrap = false, maxLines = 1).size.width.toDp().value
    } + (if (header) 12f else 16f) + 1f
    val base = FloatArray(columns)
    val spans = ArrayList<Triple<Int, Int, Float>>()
    for ((cell, _, c) in grid.placed) if (cell.colspan == 1) base[c] = maxOf(base[c], need(cell, true)) else spans += Triple(c, cell.colspan, need(cell, true))
    for (row in r.rows) {
        var c = 0
        for (cell in row) {
            if (c >= columns) break
            if (cell.colspan == 1) base[c] = maxOf(base[c], need(cell, false)) else spans += Triple(c, cell.colspan, need(cell, false))
            c += cell.colspan
        }
    }
    for ((c, span, w) in spans) {
        val end = minOf(columns, c + span)
        val have = (c until end).sumOf { base[it].toDouble() }.toFloat()
        if (have < w) base[end - 1] += w - have
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val available = maxWidth.value
        val total = base.sum()
        val widths = if (total >= available || total <= 0f) base else FloatArray(columns) { base[it] + (available - total) * base[it] / total }
        fun span(c: Int, n: Int) = (c until minOf(columns, c + n)).sumOf { widths[it].toDouble() }.toFloat()
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Column {
                if (grid.placed.isNotEmpty()) {
                    val headerRows = grid.placed.maxOf { it.second + it.first.rowspan }
                    Box(Modifier.size(width = widths.sum().dp, height = (TH_H * headerRows).dp)) {
                        for ((cell, row, c) in grid.placed) {
                            Box(
                                Modifier.offset(x = span(0, c).dp, y = (TH_H * row).dp).size(width = span(c, cell.colspan).dp, height = (TH_H * cell.rowspan).dp)
                                    .background(ExportedFilesPalette.ReportTh).border(0.5.dp, ExportedFilesPalette.ReportThBorder).padding(horizontal = 6.dp),
                                Alignment.Center,
                            ) { FT(cell.text, 11f, ExportedFilesPalette.ReportText, FontWeight.Bold, 16.5f) }
                        }
                    }
                }
                r.rows.forEachIndexed { i, row ->
                    val totalRow = row.any { it.total }
                    Row {
                        var c = 0
                        for (cell in row) {
                            if (c >= columns) break
                            val bg = when {
                                cell.total -> ExportedFilesPalette.ReportTotalRow
                                i % 2 == 1 -> ExportedFilesPalette.ReportEven
                                else -> Color.White
                            }
                            Box(
                                Modifier.size(width = span(c, cell.colspan).dp, height = TD_H.dp).background(bg).border(0.5.dp, ExportedFilesPalette.ReportTdBorder)
                                    .then(if (totalRow) Modifier.drawTopLine(accent) else Modifier).padding(horizontal = 8.dp),
                                when (cell.align) { "center" -> Alignment.Center; "left" -> Alignment.CenterEnd; else -> Alignment.CenterStart },
                            ) { FT(cell.text, 11f, cell.color?.let { Color(it) } ?: ExportedFilesPalette.ReportText, if (cell.bold) FontWeight.Bold else FontWeight.Normal, 16.5f, mono = cell.mono) }
                            c += cell.colspan
                        }
                    }
                }
            }
        }
    }
}

/** `.total-row td { border-top: 2px solid … }`. */
private fun Modifier.drawTopLine(color: Color): Modifier = drawBehind { drawRect(color, size = androidx.compose.ui.geometry.Size(size.width, 2.dp.toPx())) }

/**
 * `.meta-box` (flex، justify-between): «کلید:» پررنگ و مقدار با ۱۱/۱۴٫۶۷ (رنگ `span` قلم، تاریخ‌های 105 به رنگ لایهٔ ارقام). وقتی پهنای
 * max-content قلم‌ها از جعبه بیشتر است، CSS هر قلم را به نسبت پهنای خودش کوچک می‌کند (flex-shrink: 1)؛ همان تقسیم این‌جا با [MetaRow]
 * انجام می‌شود (مرجع: ۵۹٫۶/۱۱۷٫۳/۸۳٫۳/۵۰٫۸).
 */
@Composable
private fun MetaBox(items: List<ExportedHtmlMeta>, dates: Set<String>, p: ExportedFilesPalette, bg: Color, border: Color?, highlightLast: Boolean = false) {
    MetaRow(Modifier.fillMaxWidth().fiscalBox(bg, border, RoundedCornerShape(8.dp)).padding(10.dp)) {
        items.forEachIndexed { i, m ->
            val last = highlightLast && i == items.size - 1
            val color = m.color?.let { Color(it) } ?: if (m.value in dates) p.HtmlDate else null
            val valueStyle = SpanStyle(color = color ?: Color.Unspecified, fontWeight = if (last) FontWeight.Bold else null)
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${m.key}: ") }
                    withStyle(valueStyle) { append(WebText.nowrapDateLabel(m.value)) }
                },
                modifier = Modifier.webLineBox(11f, 14.667f),
                maxLines = 3,
                style = fiscalStyle(11f, ExportedFilesPalette.ReportText, FontWeight.Normal, 14.667f, mono = true),
            )
        }
    }
}

/** ردیف flex با justify-between و flex-shrink نسبی (پهنای هر فرزند = max-content × جای موجود ÷ جمع max-contentها، اگر جا نشود). */
@Composable
private fun MetaRow(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val avail = constraints.maxWidth
        val natural = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val total = natural.sum().coerceAtLeast(1)
        val widths = if (total <= avail) natural else natural.map { (it.toLong() * avail / total).toInt() }
        val placeables = measurables.mapIndexed { i, m -> m.measure(Constraints(minWidth = 0, maxWidth = widths[i].coerceAtLeast(0))) }
        val height = (placeables.maxOfOrNull { it.height } ?: 0).coerceIn(constraints.minHeight, constraints.maxHeight)
        val gap = if (placeables.size > 1) ((avail - widths.sum()).coerceAtLeast(0)) / (placeables.size - 1) else 0
        layout(avail, height) {
            // RTL: اولین قلم در راست.
            var x = avail
            placeables.forEachIndexed { i, pl ->
                x -= widths[i]
                pl.place(x + (widths[i] - pl.width), 0)
                x -= gap
            }
        }
    }
}
