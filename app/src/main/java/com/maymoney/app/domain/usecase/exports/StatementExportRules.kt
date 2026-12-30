package com.maymoney.app.domain.usecase.exports

import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.ExportStamp
import com.maymoney.app.domain.model.ExportedFileDraft
import com.maymoney.app.domain.model.StatementExportItem
import com.maymoney.app.domain.model.StatementExportTotals
import com.maymoney.app.domain.model.StatementReport
import com.maymoney.app.domain.model.StatementRow
import com.maymoney.app.domain.model.StatementShareExport
import com.maymoney.app.domain.usecase.reports.advanced.StatementRules
import com.maymoney.app.domain.usecase.exports.ExportFileRules.html
import com.maymoney.app.domain.usecase.exports.ExportFileRules.ot
import com.maymoney.app.domain.usecase.exports.ExportFileRules.te

/**
 * خروجی‌های «گزارش صورتحساب» (`mS`): اکسل [excel] = `G$`، PDF [pdf] = `W$` و «خروجی PDF و اشتراک‌گذاری» [share] =
 * `window.__hesabnoShareOrExportStatement` (فایل `W$` + متن خلاصه برای کلیپ‌بورد) در `067-inline.js`. با همهٔ پرچم‌ها false بایت‌های
 * اکسل، متن HTML، رکورد و متن خلاصه دقیقاً برابر WebView‌اند (آزمون تفاضلی `StatementExportRulesTest`). اصلاح‌های فقط Native
 * (پیش‌فرض true):
 * - [rtl] برگهٔ راست‌به‌چپ (B139، همان اشکال `X$`/`q$`: `G$` هم فقط `sheet["!views"]` را می‌گذارد)؛
 * - [escape] گریز HTML نام حساب، شرح و طرف حساب (B140)؛
 * - [signed] مانده/جمع منفی با «-» پیش از ارقام (B143؛ `Ot` هر رشتهٔ دارای «-» را «» می‌کند، پس ماندهٔ منفی خالی چاپ می‌شد)؛
 * - [columns] ستون‌های «بدهکار/بستانکار» از گردش واقعی قلم ([StatementExportItem.debit]/[StatementExportItem.credit]) (B145؛ WebView
 *   `amount` ناموجود را بر پایهٔ `type` می‌خواند: سند درآمد/هزینه «» و انتقال «۰»).
 * جمع‌های درست (B144) و `amount`/طرف حساب درست قلم‌ها (B145) را فراخوان (ViewModel) می‌دهد. واحد پول همیشه «ریال».
 */
object StatementExportRules {
    private val unsafe = Regex("[/\\\\?%*:|\"<>]")

    /** `t.replace(/[\/\\?%*:|"<>]/g, "_")`. */
    fun safeName(account: String): String = account.replace(unsafe, "_")

    /** `Ot(String(v))`: null (`"undefined"`) ⇒ «»؛ منفی ⇒ «» در WebView یا «-…» با [signed]. */
    fun money(value: Long?, format: String?, signed: Boolean): String = when {
        value == null -> ""
        value < 0 && signed -> "-" + ot(-value, format)
        else -> ot(value, format)
    }

    private fun docNumber(i: StatementExportItem): String =
        te(i.documentNumber?.takeIf { it.isNotEmpty() } ?: i.id?.takeIf { it.isNotEmpty() })

    private fun title(i: StatementExportItem): String = i.title?.takeIf { it.isNotEmpty() } ?: i.description?.takeIf { it.isNotEmpty() } ?: "بدون شرح"

    private fun party(i: StatementExportItem): String =
        i.category?.takeIf { it.isNotEmpty() } ?: i.to?.takeIf { it.isNotEmpty() } ?: i.from?.takeIf { it.isNotEmpty() } ?: "—"

    private fun debitText(i: StatementExportItem, format: String?, columns: Boolean): String =
        if (columns) ot(i.debit, format) else if (i.type == "income" || i.isDebit) money(i.amount, format, false) else "۰"

    private fun creditText(i: StatementExportItem, format: String?, columns: Boolean): String =
        if (columns) ot(i.credit, format) else if (i.type == "expense" || i.isCredit) money(i.amount, format, false) else "۰"

    private fun runningText(i: StatementExportItem, format: String?, signed: Boolean): String = money(i.runningBalance ?: i.amount, format, signed)

    /** ردیف‌های جدول اکسل (`tableData` در `G$`). */
    fun rows(items: List<StatementExportItem>, format: String?, signed: Boolean = true, columns: Boolean = true): List<List<Pair<String, String?>>> =
        items.mapIndexed { g, b ->
            listOf(
                "ردیف" to te((g + 1).toString()),
                "تاریخ" to te(b.date.orEmpty()),
                "شماره سند" to docNumber(b),
                "شرح تراکنش" to title(b),
                "طرف حساب / سرفصل" to party(b),
                "بدهکار (افزایش)" to debitText(b, format, columns),
                "بستانکار (کاهش)" to creditText(b, format, columns),
                "مانده پس از تراکنش" to runningText(b, format, signed),
                "یادداشت" to b.notes.orEmpty(),
            )
        }

    private fun summaryStats(account: String, count: Int) = listOf(
        "حساب" to account,
        "تعداد اسناد" to "${te(count.toString())} سند",
        "واحد پول" to ExportFileRules.CURRENCY,
    )

    /** `G$`. */
    fun excel(
        account: String,
        items: List<StatementExportItem>,
        stamp: ExportStamp,
        rtl: Boolean = true,
        signed: Boolean = true,
        columns: Boolean = true,
    ): ExportFile {
        val table = rows(items, stamp.numberFormat, signed, columns)
        val filename = "صورتحساب_${safeName(account)}_${ExportFileRules.fileDate(stamp.today)}.xlsx"
        val bytes = XlsxSheetWriter.workbook("صورتحساب", table, rtl)
        val record = ExportedFileDraft(
            ExportFileRules.id(stamp.timestamp), "صورتحساب $account", filename, "excel", "statement", stamp.createdAt, stamp.timestamp,
            ExportFileRules.sizeLabel(bytes.size.toLong()), table, null, summaryStats(account, items.size), items.size,
        )
        return ExportFile(filename, XlsxSheetWriter.MIME, bytes, record)
    }

    /** `W$`؛ [totals] null یعنی آرگومان `a` نداده شده (بی کادر جمع‌ها). */
    fun pdf(
        account: String,
        items: List<StatementExportItem>,
        totals: StatementExportTotals?,
        stamp: ExportStamp,
        escape: Boolean = true,
        signed: Boolean = true,
        columns: Boolean = true,
    ): ExportFile {
        val nf = stamp.numberFormat
        val n = ExportFileRules.CURRENCY
        fun u(v: String) = if (escape) html(v) else v
        val filename = "صورتحساب_${safeName(account)}_${ExportFileRules.fileDate(stamp.today)}.pdf.html"
        val rowsHtml = items.mapIndexed { b, p ->
            """
    <tr>
      <td style="text-align: center;">${te((b + 1).toString())}</td>
      <td style="text-align: center; font-family: monospace;">${u(te(p.date.orEmpty()))}</td>
      <td style="text-align: center; font-family: monospace;">${u(docNumber(p))}</td>
      <td>${u(title(p))}</td>
      <td>${u(party(p))}</td>
      <td style="text-align: left; font-family: monospace; color: #059669;">${debitText(p, nf, columns)}</td>
      <td style="text-align: left; font-family: monospace; color: #e11d48;">${creditText(p, nf, columns)}</td>
      <td style="text-align: left; font-family: monospace; font-weight: bold;">${runningText(p, nf, signed)}</td>
    </tr>
  """
        }.joinToString("")
        val a = u(account)
        val totalsHtml = if (totals == null) "" else """
  <div class="meta-box" style="background: #f0fdf4; border: 1px solid #bbf7d0;">
    <div><strong>جمع بدهکار:</strong> ${money(totals.totalDebit, nf, signed)} $n</div>
    <div><strong>جمع بستانکار:</strong> ${money(totals.totalCredit, nf, signed)} $n</div>
    <div><strong>مانده نهایی:</strong> <span style="font-weight: bold; color: #059669;">${money(totals.finalBalance, nf, signed)} $n</span></div>
  </div>
  """
        val doc = """<!DOCTYPE html>
<html lang="fa" dir="rtl">
<head>
  <meta charset="UTF-8">
  <title>صورتحساب $a</title>
  <style>
    body { font-family: 'IRANSans', 'Vazirmatn', system-ui, -apple-system, sans-serif; background: #fff; color: #1c1917; margin: 20px; font-size: 12px; }
    .header { text-align: center; border-bottom: 2px solid #059669; padding-bottom: 12px; margin-bottom: 16px; }
    .title { font-size: 18px; font-weight: bold; margin: 0; color: #059669; }
    .subtitle { font-size: 12px; color: #57534e; margin-top: 4px; }
    .meta-box { display: flex; justify-content: space-between; background: #f5f5f4; border-radius: 8px; padding: 10px; margin-bottom: 16px; font-size: 11px; }
    table { width: 100%; border-collapse: collapse; margin-bottom: 16px; }
    th { background: #e7e5e4; border: 1px solid #d6d3d1; padding: 8px 6px; font-size: 11px; font-weight: bold; }
    td { border: 1px solid #e7e5e4; padding: 6px 8px; font-size: 11px; }
    tr:nth-child(even) { background: #fafaf9; }
    .footer { text-align: center; font-size: 10px; color: #78716c; border-top: 1px solid #e7e5e4; padding-top: 8px; margin-top: 24px; }
    @media print {
      body { margin: 0; }
      .no-print { display: none; }
    }
  </style>
</head>
<body>
  <div class="header">
    <h1 class="title">گزارش صورتحساب تفکیکی</h1>
    <div class="subtitle">My Money · صورتحساب: <strong>$a</strong></div>
  </div>
  <div class="meta-box">
    <div><strong>حساب:</strong> $a</div>
    <div><strong>تاریخ گزارش:</strong> ${te(stamp.today)}</div>
    <div><strong>تعداد تراکنش‌ها:</strong> ${te(items.size.toString())} سند</div>
    <div><strong>واحد پول:</strong> $n</div>
  </div>
  <table>
    <thead>
      <tr>
        <th style="width: 35px;">ردیف</th>
        <th style="width: 75px;">تاریخ</th>
        <th style="width: 55px;">سند #</th>
        <th>شرح سند</th>
        <th>طرف حساب / سرفصل</th>
        <th style="width: 85px;">بدهکار</th>
        <th style="width: 85px;">بستانکار</th>
        <th style="width: 90px;">مانده</th>
      </tr>
    </thead>
    <tbody>
      $rowsHtml
    </tbody>
  </table>
  $totalsHtml
  <div class="footer">
    گزارش رسمی استخراج‌شده از نرم‌افزار My Money · ${te(stamp.createdAt)}
  </div>

</body>
</html>"""
        val bytes = doc.encodeToByteArray()
        val record = ExportedFileDraft(
            ExportFileRules.id(stamp.timestamp), "صورتحساب $account (PDF)", filename, "pdf", "statement", stamp.createdAt, stamp.timestamp,
            ExportFileRules.sizeLabel(bytes.size.toLong()), null, doc, summaryStats(account, items.size), items.size,
        )
        return ExportFile(filename, ExportFileRules.HTML_MIME, bytes, record)
    }

    /** متن خلاصهٔ `__hesabnoShareOrExportStatement` (کپی در کلیپ‌بورد): سربرگ، سه جمع، جداکننده و پنج قلم نخست. */
    fun summary(account: String, items: List<StatementExportItem>, totals: StatementExportTotals?, stamp: ExportStamp, signed: Boolean = true): String {
        val nf = stamp.numberFormat
        val n = ExportFileRules.CURRENCY
        // `(a && a.totalDebit) || 0`: undefined/۰ ⇒ ۰.
        fun total(v: Long?) = money(v?.takeIf { it != 0L } ?: 0L, nf, signed)
        return (
            listOf(
                "📊 صورتحساب: $account",
                "📅 تاریخ گزارش: ${te(stamp.today)}",
                "➕ جمع بدهکار/ورودی: ${total(totals?.totalDebit)} $n",
                "➖ جمع بستانکار/خروجی: ${total(totals?.totalCredit)} $n",
                "💰 مانده نهایی: ${total(totals?.finalBalance)} $n",
                "━━━━━━━━━━━━━━",
            ) + items.take(5).mapIndexed { x, u ->
                "${te((x + 1).toString())}) ${te(u.date.orEmpty())} · ${u.title?.takeIf { it.isNotEmpty() } ?: u.description?.takeIf { it.isNotEmpty() } ?: "سند"} · " +
                    "${money(u.amount?.takeIf { it != 0L } ?: 0L, nf, signed)} $n"
            }
            ).joinToString("\n")
    }

    /** `__hesabnoShareOrExportStatement` (بی `navigator.share`؛ کلیپ‌بورد کار میزبان است). */
    fun share(
        account: String,
        items: List<StatementExportItem>,
        totals: StatementExportTotals?,
        stamp: ExportStamp,
        escape: Boolean = true,
        signed: Boolean = true,
        columns: Boolean = true,
    ): StatementShareExport =
        StatementShareExport(pdf(account, items, totals, stamp, escape, signed, columns), summary(account, items, totals, stamp, signed))

    /**
     * ردیف‌های دیده‌شده ⇒ اقلام خروجی (`$e`): شماره و تاریخ سند، شرح، طرف حساب کارت (به‌جای `category`/`to`/`from`)، گردش
     * بدهکار/بستانکار، `amount` = گردش ردیف (B145؛ WebView این کلید را ندارد)، ماندهٔ پس از ردیف و توضیحات.
     */
    fun items(rows: List<StatementRow>): List<StatementExportItem> = rows.map { r ->
        StatementExportItem(
            id = r.key, documentNumber = r.documentNumber, date = r.date, title = r.title, category = r.party, type = r.type,
            amount = maxOf(r.debit, r.credit), debit = r.debit, credit = r.credit, runningBalance = r.running, notes = r.notes,
        )
    }

    /**
     * «PDF / اشتراک» صورتحساب تمام‌صفحهٔ خانه (`A9`، `data-hesabno-export-statement-pdf`): همان
     * `__hesabnoShareOrExportStatement(t.name, T, z, {totalDebit: k, totalCredit: S, finalBalance: _})` با ردیف‌های همان صفحه به
     * همان چیدمان ([desc] = «جدید به قدیم»)، جمع ورودی/خروجی و ماندهٔ نهایی همان سطر جمع گردش ([report]) و نام سرفصل ([account] =
     * `t.name`). A9 تابع پیام (`o`) نمی‌دهد ⇒ پیامی بالای صفحه نیست. خروجی همان [share] برش C-9b است (فایل `W$` + متن خلاصه).
     */
    fun accountStatementShare(account: String, report: StatementReport, desc: Boolean, stamp: ExportStamp): StatementShareExport =
        share(
            account, items(StatementRules.visible(report.rows, "", desc)),
            StatementExportTotals(report.totalDebits, report.totalCredits, report.closing), stamp,
        )

    /** پیام `se`/`Le` صفحهٔ صورتحساب. */
    fun toast(account: String, pdf: Boolean): String =
        "خروجی ${if (pdf) "PDF" else "اکسل"} صورتحساب «$account» در فایل‌های خروجی ذخیره و دانلود شد ✓"
}
