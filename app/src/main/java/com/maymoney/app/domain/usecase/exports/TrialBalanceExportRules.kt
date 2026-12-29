package com.maymoney.app.domain.usecase.exports

import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.ExportStamp
import com.maymoney.app.domain.model.ExportedFileDraft
import com.maymoney.app.domain.model.TrialBalanceRow
import com.maymoney.app.domain.model.TrialExportRow
import com.maymoney.app.domain.model.TrialExportTotals
import com.maymoney.app.domain.usecase.exports.ExportFileRules.html
import com.maymoney.app.domain.usecase.exports.ExportFileRules.ot
import com.maymoney.app.domain.usecase.exports.ExportFileRules.te

/**
 * خروجی‌های «ترازنامه آزمایشی استاندارد» (`tq`): [flatten] = `F` (برگ‌های کل درخت، نه فهرست جست‌وجوشده)، اکسل [excel] = `q$` و PDF
 * [pdf] = `Y$` در `067-inline.js`. ارقام همان ارقام صفحهٔ Native‌اند (B36/B37). بایت‌های اکسل و متن HTML با WebView برابرند (آزمون
 * تفاضلی) جز برگهٔ راست‌به‌چپ (B139) و گریز HTML نام سرفصل (B140).
 */
object TrialBalanceExportRules {
    /** `F`: هر ردیف بی فرزند (حتی سرفصل سطح ۱ خالی) با نام `"  ".repeat(level - 1) + name`. */
    fun flatten(groups: List<TrialBalanceRow>): List<TrialExportRow> {
        val out = ArrayList<TrialExportRow>()
        fun walk(rows: List<TrialBalanceRow>) {
            rows.forEach { y ->
                if (y.children.isEmpty()) {
                    out += TrialExportRow(y.code, "  ".repeat(maxOf(0, y.level - 1)) + y.name, y.totalDebits, y.totalCredits, y.debitBalance, y.creditBalance)
                } else walk(y.children)
            }
        }
        walk(groups)
        return out
    }

    private fun balanced(s: TrialExportTotals?) = s?.debitBalance == s?.creditBalance

    /** ردیف‌های جدول اکسل (`tableData`) به‌علاوهٔ «جمع کل». */
    fun rows(rows: List<TrialExportRow>, totals: TrialExportTotals?, numberFormat: String?): List<List<Pair<String, String?>>> {
        val out = rows.mapIndexed { b, p ->
            listOf(
                "ردیف" to te((b + 1).toString()),
                "کد حساب" to te(p.code.orEmpty()),
                "نام حساب" to p.name,
                "گردش بدهکار" to ot(p.debitFlow, numberFormat),
                "گردش بستانکار" to ot(p.creditFlow, numberFormat),
                "مانده بدهکار" to ot(p.debitBalance, numberFormat),
                "مانده بستانکار" to ot(p.creditBalance, numberFormat),
            )
        }.toMutableList()
        if (totals != null) out += listOf(
            "ردیف" to "جمع کل",
            "کد حساب" to "—",
            "نام حساب" to "مجموع تراز",
            "گردش بدهکار" to ot(totals.debitFlow, numberFormat),
            "گردش بستانکار" to ot(totals.creditFlow, numberFormat),
            "مانده بدهکار" to ot(totals.debitBalance, numberFormat),
            "مانده بستانکار" to ot(totals.creditBalance, numberFormat),
        )
        return out
    }

    /** `q$`؛ [rtl] = اصلاح B139. */
    fun excel(rows: List<TrialExportRow>, totals: TrialExportTotals?, stamp: ExportStamp, rtl: Boolean = true): ExportFile {
        val table = rows(rows, totals, stamp.numberFormat)
        val filename = "ترازنامه_آزمایشی_${ExportFileRules.fileDate(stamp.today)}.xlsx"
        val bytes = XlsxSheetWriter.workbook("ترازنامه آزمایشی", table, rtl)
        val record = ExportedFileDraft(
            ExportFileRules.id(stamp.timestamp), "ترازنامه آزمایشی چهارستونی", filename, "excel", "trialBalance", stamp.createdAt, stamp.timestamp,
            ExportFileRules.sizeLabel(bytes.size.toLong()), table, null,
            listOf(
                "تعداد حساب‌ها" to "${te(rows.size.toString())} حساب",
                "وضعیت تراز" to if (balanced(totals)) "کاملاً متوازن ✓" else "نامتوازن",
                "واحد پول" to ExportFileRules.CURRENCY,
            ),
            rows.size,
        )
        return ExportFile(filename, XlsxSheetWriter.MIME, bytes, record)
    }

    /** `Y$`؛ [escape] = اصلاح B140. */
    fun pdf(rows: List<TrialExportRow>, totals: TrialExportTotals?, stamp: ExportStamp, escape: Boolean = true): ExportFile {
        val nf = stamp.numberFormat
        fun u(v: String) = if (escape) html(v) else v
        val filename = "ترازنامه_آزمایشی_${ExportFileRules.fileDate(stamp.today)}.pdf.html"
        val rowsHtml = rows.mapIndexed { m, f ->
            """
    <tr>
      <td style="text-align: center;">${te((m + 1).toString())}</td>
      <td style="text-align: center; font-family: monospace;">${u(te(f.code.orEmpty()))}</td>
      <td>${u(f.name)}</td>
      <td style="text-align: left; font-family: monospace;">${ot(f.debitFlow, nf)}</td>
      <td style="text-align: left; font-family: monospace;">${ot(f.creditFlow, nf)}</td>
      <td style="text-align: left; font-family: monospace; font-weight: bold; color: #059669;">${ot(f.debitBalance, nf)}</td>
      <td style="text-align: left; font-family: monospace; font-weight: bold; color: #e11d48;">${ot(f.creditBalance, nf)}</td>
    </tr>
  """
        }.joinToString("")
        val status = if (balanced(totals)) "<span style=\"color: #059669;\">کاملاً متوازن ✓</span>" else "<span style=\"color: #e11d48;\">نامتوازن</span>"
        val totalRow = if (totals == null) "" else """
      <tr class="total-row">
        <td colspan="3" style="text-align: center;">جمع کل</td>
        <td style="text-align: left; font-family: monospace;">${ot(totals.debitFlow, nf)}</td>
        <td style="text-align: left; font-family: monospace;">${ot(totals.creditFlow, nf)}</td>
        <td style="text-align: left; font-family: monospace; color: #059669;">${ot(totals.debitBalance, nf)}</td>
        <td style="text-align: left; font-family: monospace; color: #e11d48;">${ot(totals.creditBalance, nf)}</td>
      </tr>
      """
        val doc = """<!DOCTYPE html>
<html lang="fa" dir="rtl">
<head>
  <meta charset="UTF-8">
  <title>ترازنامه آزمایشی چهارستونی</title>
  <style>
    body { font-family: 'IRANSans', 'Vazirmatn', system-ui, -apple-system, sans-serif; background: #fff; color: #1c1917; margin: 20px; font-size: 11px; }
    .header { text-align: center; border-bottom: 2px solid #0d9488; padding-bottom: 12px; margin-bottom: 16px; }
    .title { font-size: 18px; font-weight: bold; margin: 0; color: #0d9488; }
    .subtitle { font-size: 12px; color: #57534e; margin-top: 4px; }
    .meta-box { display: flex; justify-content: space-between; background: #f5f5f4; border-radius: 8px; padding: 10px; margin-bottom: 16px; font-size: 11px; }
    table { width: 100%; border-collapse: collapse; margin-bottom: 16px; }
    th { background: #e7e5e4; border: 1px solid #d6d3d1; padding: 8px 6px; font-size: 11px; font-weight: bold; }
    td { border: 1px solid #e7e5e4; padding: 6px 8px; font-size: 11px; }
    tr:nth-child(even) { background: #fafaf9; }
    .total-row td { background: #f0fdfa; font-weight: bold; border-top: 2px solid #0d9488; }
    .footer { text-align: center; font-size: 10px; color: #78716c; border-top: 1px solid #e7e5e4; padding-top: 8px; margin-top: 24px; }
  </style>
</head>
<body>
  <div class="header">
    <h1 class="title">ترازنامه آزمایشی چهارستونی (گردش و مانده)</h1>
    <div class="subtitle">My Money · تاریخ تهیه: ${te(stamp.today)}</div>
  </div>
  <div class="meta-box">
    <div><strong>تعداد حساب‌ها:</strong> ${te(rows.size.toString())}</div>
    <div><strong>واحد پول:</strong> ${ExportFileRules.CURRENCY}</div>
    <div><strong>وضعیت تراز:</strong> $status</div>
  </div>
  <table>
    <thead>
      <tr>
        <th rowspan="2" style="width: 35px;">ردیف</th>
        <th rowspan="2" style="width: 60px;">کد</th>
        <th rowspan="2">نام سرفصل حساب</th>
        <th colspan="2" style="text-align: center;">گردش عملیات دوره</th>
        <th colspan="2" style="text-align: center;">مانده پایان دوره</th>
      </tr>
      <tr>
        <th style="width: 85px;">گردش بدهکار</th>
        <th style="width: 85px;">گردش بستانکار</th>
        <th style="width: 85px;">مانده بدهکار</th>
        <th style="width: 85px;">مانده بستانکار</th>
      </tr>
    </thead>
    <tbody>
      $rowsHtml
      $totalRow
    </tbody>
  </table>
  <div class="footer">
    گزارش رسمی تراز آزمایشی استخراج‌شده از My Money · ${te(stamp.createdAt)}
  </div>
</body>
</html>"""
        val bytes = doc.encodeToByteArray()
        val record = ExportedFileDraft(
            ExportFileRules.id(stamp.timestamp), "ترازنامه آزمایشی چهارستونی (PDF)", filename, "pdf", "trialBalance", stamp.createdAt, stamp.timestamp,
            ExportFileRules.sizeLabel(bytes.size.toLong()), null, doc,
            listOf("تعداد سرفصل‌ها" to "${te(rows.size.toString())} حساب", "واحد پول" to ExportFileRules.CURRENCY), rows.size,
        )
        return ExportFile(filename, ExportFileRules.HTML_MIME, bytes, record)
    }
}
