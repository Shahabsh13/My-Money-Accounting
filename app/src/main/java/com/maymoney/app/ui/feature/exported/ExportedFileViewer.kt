package com.maymoney.app.ui.feature.exported

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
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
                report != null -> HtmlReport(report, p)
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
        Modifier.fillMaxWidth().fiscalBox(p.SummaryBg, p.SummaryBorder, RoundedCornerShape(15.dp)).padding(12.25.dp),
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
 * گزارش HTML ساده‌شدهٔ بومی (کارت سفید با رنگ‌های CSS خود گزارش `W$`): عنوان سبز، زیرعنوان، کادر اطلاعات، جدول با اسکرول افقی،
 * کادر جمع‌ها و پانویس. HTML اجرا نمی‌شود؛ فقط متن‌ها از [ExportedHtmlReport] می‌آیند.
 */
@Composable
private fun HtmlReport(r: ExportedHtmlReport, p: ExportedFilesPalette) {
    // جعبه‌های سطر از computed style مرجع `exported-html-*.txt`: h1 ۱۸/۲۴، زیرعنوان ۱۲/۱۶، meta-box ۱۱/۱۴٫۶۷، پانویس ۱۰/۱۳٫۳۳.
    Column(Modifier.fillMaxWidth().fiscalBox(Color.White, p.HtmlBorder, RoundedCornerShape(15.dp)).padding(16.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            FT(r.title, 18f, ExportedFilesPalette.ReportGreen, FontWeight.Bold, 24f, align = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildAnnotatedString {
                    append(r.subtitle + " ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(r.subtitleStrong) }
                },
                modifier = Modifier.webLineBox(12f, 16f),
                style = fiscalStyle(12f, ExportedFilesPalette.ReportSub, FontWeight.Normal, 16f, align = TextAlign.Center),
            )
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(ExportedFilesPalette.ReportGreen))
        }
        Spacer(Modifier.height(16.dp))
        MetaBox(r.meta, ExportedFilesPalette.ReportMeta, null)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            r.headers.indices.forEach { c ->
                Column(Modifier.width(IntrinsicSize.Max)) {
                    Box(
                        Modifier.fillMaxWidth().height(32.dp).background(ExportedFilesPalette.ReportTh).border(0.5.dp, ExportedFilesPalette.ReportThBorder)
                            .padding(horizontal = 6.dp),
                        Alignment.Center,
                    ) { FT(r.headers[c], 11f, ExportedFilesPalette.ReportText, FontWeight.Bold, 16.5f) }
                    r.rows.forEachIndexed { i, row ->
                        val color = when (c) {
                            5 -> ExportedFilesPalette.ReportGreen
                            6 -> ExportedFilesPalette.ReportRose
                            else -> ExportedFilesPalette.ReportText
                        }
                        Box(
                            Modifier.fillMaxWidth().height(30.dp).background(if (i % 2 == 1) ExportedFilesPalette.ReportEven else Color.White)
                                .border(0.5.dp, ExportedFilesPalette.ReportTdBorder).padding(horizontal = 8.dp),
                            if (c >= 5) Alignment.CenterEnd else if (c <= 2) Alignment.Center else Alignment.CenterStart,
                        ) { FT(row.getOrElse(c) { "" }, 11f, color, if (c == 7) FontWeight.Bold else FontWeight.Normal, 16.5f, mono = c != 3 && c != 4) }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (r.totals.isNotEmpty()) {
            MetaBox(r.totals, ExportedFilesPalette.ReportTotalsBg, ExportedFilesPalette.ReportTotalsBorder, highlightLast = true)
            Spacer(Modifier.height(24.dp))
        }
        Box(Modifier.fillMaxWidth().background(Color.White).padding(top = 0.dp)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(ExportedFilesPalette.ReportTdBorder))
        }
        Spacer(Modifier.height(8.dp))
        FT(r.footer, 10f, ExportedFilesPalette.ReportFooter, FontWeight.Normal, 13.333f, maxLines = 2, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * `.meta-box` (flex، justify-between): «کلید:» پررنگ و مقدار با ۱۱/۱۴٫۶۷. وقتی پهنای max-content قلم‌ها از جعبه بیشتر است، CSS
 * هر قلم را به نسبت پهنای خودش کوچک می‌کند (flex-shrink: 1)؛ همان تقسیم این‌جا با [MetaRow] انجام می‌شود (مرجع: ۵۹٫۶/۱۱۷٫۳/۸۳٫۳/۵۰٫۸).
 */
@Composable
private fun MetaBox(items: List<Pair<String, String>>, bg: Color, border: Color?, highlightLast: Boolean = false) {
    MetaRow(Modifier.fillMaxWidth().fiscalBox(bg, border, RoundedCornerShape(8.dp)).padding(10.dp)) {
        items.forEachIndexed { i, (k, v) ->
            val valueStyle = if (highlightLast && i == items.size - 1) SpanStyle(color = ExportedFilesPalette.ReportGreen, fontWeight = FontWeight.Bold) else SpanStyle()
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$k: ") }
                    withStyle(valueStyle) { append(WebText.nowrapDateLabel(v)) }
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
