package com.maymoney.app.domain.usecase.exports

import com.maymoney.app.domain.model.BalanceExportAccount
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.ExportStamp
import com.maymoney.app.domain.model.ExportedFileDraft
import com.maymoney.app.domain.usecase.exports.ExportFileRules.html
import com.maymoney.app.domain.usecase.exports.ExportFileRules.ot
import com.maymoney.app.domain.usecase.exports.ExportFileRules.te

/**
 * خروجی‌های «گزارش مانده ها» (`tU`): اکسل [excel] = `X$` و PDF [pdf] = `K$` در `067-inline.js`، روی همهٔ سرفصل‌ها به ترتیب (`s.map(… balance
 * …)`). بایت‌های اکسل و متن HTML با WebView برابرند (آزمون تفاضلی `ExportFileRulesTest`) جز اصلاح‌های فقط Native: برگهٔ راست‌به‌چپ (B139)
 * و گریز HTML متن سرفصل (B140). واحد پول همیشه «ریال» (Native هرگز `hesabno:currency` را نمی‌خواند).
 */
object BalancesExportRules {
    private fun debitNature(a: BalanceExportAccount) =
        a.nature == "debit" || a.group == "bank" || a.group == "cash" || a.group == "asset" || a.group == "expense" || a.group == "debtors"

    private fun status(a: BalanceExportAccount): String {
        val g = a.balance
        return when {
            g == 0L -> "تسویه"
            debitNature(a) -> if (g > 0) "بدهکار" else "بستانکار"
            else -> if (g > 0) "بستانکار" else "بدهکار"
        }
    }

    private fun groupText(a: BalanceExportAccount): String =
        a.groupName?.takeIf { it.isNotEmpty() } ?: a.group?.takeIf { it.isNotEmpty() } ?: "—"

    /** ردیف‌های جدول اکسل (`tableData`). */
    fun rows(accounts: List<BalanceExportAccount>, numberFormat: String?): List<List<Pair<String, String?>>> = accounts.mapIndexed { p, m ->
        val b = debitNature(m)
        listOf(
            "ردیف" to te((p + 1).toString()),
            "کد حساب" to te(m.code.orEmpty()),
            "نام حساب" to m.name,
            "گروه حساب" to groupText(m),
            "ماهیت حساب" to if (b) "بدهکار" else if (m.nature == "credit") "بستانکار" else "معمولی",
            "مانده نهایی" to ot(kotlin.math.abs(m.balance), numberFormat),
            "وضعیت مانده" to status(m),
        )
    }

    /** `X$`؛ [rtl] = اصلاح B139 (Native همیشه true). */
    fun excel(accounts: List<BalanceExportAccount>, stamp: ExportStamp, rtl: Boolean = true): ExportFile {
        val table = rows(accounts, stamp.numberFormat)
        val filename = "مانده_حساب‌ها_${ExportFileRules.fileDate(stamp.today)}.xlsx"
        val bytes = XlsxSheetWriter.workbook("مانده حساب‌ها", table, rtl)
        val record = ExportedFileDraft(
            ExportFileRules.id(stamp.timestamp), "گزارش مانده حساب‌ها", filename, "excel", "balances", stamp.createdAt, stamp.timestamp,
            ExportFileRules.sizeLabel(bytes.size.toLong()), table, null,
            listOf("تعداد حساب‌ها" to "${te(accounts.size.toString())} حساب", "واحد پول" to ExportFileRules.CURRENCY), accounts.size,
        )
        return ExportFile(filename, XlsxSheetWriter.MIME, bytes, record)
    }

    /** `K$`؛ [escape] = اصلاح B140 (Native همیشه true). */
    fun pdf(accounts: List<BalanceExportAccount>, stamp: ExportStamp, escape: Boolean = true): ExportFile {
        fun u(v: String?) = if (escape) html(v) else v ?: "undefined"
        val filename = "مانده_حساب‌ها_${ExportFileRules.fileDate(stamp.today)}.pdf.html"
        val rowsHtml = accounts.mapIndexed { f, x ->
            val p = x.balance
            """
    <tr>
      <td style="text-align: center;">${te((f + 1).toString())}</td>
      <td style="text-align: center; font-family: monospace;">${u(te(x.code.orEmpty()))}</td>
      <td><strong>${u(x.name)}</strong></td>
      <td>${u(groupText(x))}</td>
      <td style="text-align: left; font-family: monospace; font-weight: bold; color: ${if (p >= 0) "#059669" else "#e11d48"};">
        ${ot(kotlin.math.abs(p), stamp.numberFormat)}
      </td>
      <td style="text-align: center;">${status(x)}</td>
    </tr>
  """
        }.joinToString("")
        val doc = """<!DOCTYPE html>
<html lang="fa" dir="rtl">
<head>
  <meta charset="UTF-8">
  <title>گزارش مانده حساب‌ها</title>
  <style>
    body { font-family: 'IRANSans', 'Vazirmatn', system-ui, -apple-system, sans-serif; background: #fff; color: #1c1917; margin: 20px; font-size: 12px; }
    .header { text-align: center; border-bottom: 2px solid #0284c7; padding-bottom: 12px; margin-bottom: 16px; }
    .title { font-size: 18px; font-weight: bold; margin: 0; color: #0284c7; }
    .subtitle { font-size: 12px; color: #57534e; margin-top: 4px; }
    table { width: 100%; border-collapse: collapse; margin-bottom: 16px; }
    th { background: #e7e5e4; border: 1px solid #d6d3d1; padding: 8px 6px; font-size: 11px; font-weight: bold; }
    td { border: 1px solid #e7e5e4; padding: 6px 8px; font-size: 11px; }
    tr:nth-child(even) { background: #fafaf9; }
    .footer { text-align: center; font-size: 10px; color: #78716c; border-top: 1px solid #e7e5e4; padding-top: 8px; margin-top: 24px; }
  </style>
</head>
<body>
  <div class="header">
    <h1 class="title">گزارش مانده تفکیکی سرفصل حساب‌ها</h1>
    <div class="subtitle">My Money · تاریخ: ${te(stamp.today)} · واحد پول: ${ExportFileRules.CURRENCY}</div>
  </div>
  <table>
    <thead>
      <tr>
        <th style="width: 35px;">ردیف</th>
        <th style="width: 65px;">کد</th>
        <th>نام حساب</th>
        <th>گروه حساب</th>
        <th style="width: 100px;">مانده</th>
        <th style="width: 90px;">وضعیت</th>
      </tr>
    </thead>
    <tbody>
      $rowsHtml
    </tbody>
  </table>
  <div class="footer">
    گزارش رسمی مانده حساب‌ها استخراج‌شده از My Money · ${te(stamp.createdAt)}
  </div>
</body>
</html>"""
        val bytes = doc.encodeToByteArray()
        val record = ExportedFileDraft(
            ExportFileRules.id(stamp.timestamp), "گزارش مانده حساب‌ها (PDF)", filename, "pdf", "balances", stamp.createdAt, stamp.timestamp,
            ExportFileRules.sizeLabel(bytes.size.toLong()), null, doc,
            listOf("تعداد حساب‌ها" to "${te(accounts.size.toString())} حساب", "واحد پول" to ExportFileRules.CURRENCY), accounts.size,
        )
        return ExportFile(filename, ExportFileRules.HTML_MIME, bytes, record)
    }
}
