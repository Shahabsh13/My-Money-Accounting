package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.ExportedHtmlReport

/**
 * تبدیل `contentHtml` خروجی‌های PDF (قالب `W$` در 067: `.header` با `h1.title` و `.subtitle`، دو `.meta-box`، یک `table` و
 * `.footer`) به [ExportedHtmlReport] برای نمایش بومی ساده‌شده. فقط متن برداشته می‌شود (تگ‌ها حذف، موجودیت‌های HTML پایه باز
 * می‌شوند)؛ هیچ HTML یا اسکریپتی اجرا نمی‌شود. HTML ناشناخته ⇒ null (نمایشگر پیام «اطلاعات خام…» را نشان می‌دهد).
 */
object ExportedHtmlReportMapper {
    private val tag = Regex("<[^>]*>")
    private val space = Regex("\\s+")
    private val opts = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)

    fun parse(html: String?): ExportedHtmlReport? {
        if (html.isNullOrBlank()) return null
        val body = html.replace(Regex("<(script|style)[^>]*>.*?</\\1>", opts), "")
        val title = first(body, "<h1[^>]*>(.*?)</h1>")?.let(::text) ?: return null
        val subtitleHtml = first(body, "<div class=\"subtitle\"[^>]*>(.*?)</div>").orEmpty()
        val strong = first(subtitleHtml, "<strong[^>]*>(.*?)</strong>")?.let(::text).orEmpty()
        val subtitle = text(subtitleHtml.replace(Regex("<strong[^>]*>.*?</strong>", opts), ""))
        val boxes = Regex("<div class=\"meta-box\"[^>]*>(.*?)</div>\\s*(?=<table|<div class=\"meta-box\"|<div class=\"footer\"|</body>|$)", opts)
            .findAll(body).map { pairs(it.groupValues[1]) }.toList()
        val table = first(body, "<table[^>]*>(.*?)</table>").orEmpty()
        val headers = Regex("<th[^>]*>(.*?)</th>", opts).findAll(table).map { text(it.groupValues[1]) }.toList()
        val tbody = first(table, "<tbody[^>]*>(.*?)</tbody>").orEmpty()
        val rows = Regex("<tr[^>]*>(.*?)</tr>", opts).findAll(tbody).map { row ->
            Regex("<td[^>]*>(.*?)</td>", opts).findAll(row.groupValues[1]).map { text(it.groupValues[1]) }.toList()
        }.filter { it.isNotEmpty() }.toList()
        val footer = first(body, "<div class=\"footer\"[^>]*>(.*?)</div>")?.let(::text).orEmpty()
        return ExportedHtmlReport(
            title = title, subtitle = subtitle, subtitleStrong = strong,
            meta = boxes.getOrElse(0) { emptyList() }, headers = headers, rows = rows,
            totals = boxes.getOrElse(1) { emptyList() }, footer = footer,
        )
    }

    /** `<div><strong>کلید:</strong> مقدار</div>` ⇒ (کلید، مقدار)، دونقطه حذف. */
    private fun pairs(box: String): List<Pair<String, String>> =
        Regex("<div[^>]*>(.*?)</div>", opts).findAll(box).map { cell ->
            val inner = cell.groupValues[1]
            val key = first(inner, "<strong[^>]*>(.*?)</strong>")?.let(::text).orEmpty().removeSuffix(":").trim()
            val value = text(inner.replaceFirst(Regex("<strong[^>]*>.*?</strong>", opts), ""))
            key to value
        }.toList()

    private fun first(source: String, pattern: String): String? = Regex(pattern, opts).find(source)?.groupValues?.get(1)

    private fun text(fragment: String): String = space.replace(
        tag.replace(fragment, "")
            .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
            .replace("&amp;", "&"),
        " ",
    ).trim()
}
