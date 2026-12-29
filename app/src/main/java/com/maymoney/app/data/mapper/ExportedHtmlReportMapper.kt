package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.ExportedHtmlCell
import com.maymoney.app.domain.model.ExportedHtmlMeta
import com.maymoney.app.domain.model.ExportedHtmlReport

/**
 * تبدیل `contentHtml` خروجی‌های PDF به [ExportedHtmlReport] برای نمایش بومی (قالب‌های 067: `W$` صورتحساب، `K$` مانده‌ها، `Y$` ترازنامهٔ
 * آزمایشی — `.header` با `h1.title` و `.subtitle`، صفر تا دو `.meta-box`، یک `table` با `thead`/`tbody` و `.footer`). فقط متن و سبک
 * برداشته می‌شود: رنگ عنوان و خط سربرگ از `<style>`، رنگ/چینش/پررنگی/monospace هر خانه از `style` درون‌خطی، `colspan`/`rowspan`، ردیف
 * `total-row`. فقط برچسب‌های واقعی HTML (`<` + حرف لاتین) حذف می‌شوند، پس متن خام WebView مثل «<ماهانه>» (همان‌طور که مرورگر نشان
 * می‌دهد) می‌ماند؛ موجودیت‌های پایه باز می‌شوند. هیچ HTML یا اسکریپتی اجرا نمی‌شود. HTML ناشناخته ⇒ null.
 */
object ExportedHtmlReportMapper {
    private val tag = Regex("</?[A-Za-z!][^>]*>")
    private val space = Regex("\\s+")
    private val opts = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)

    fun parse(html: String?): ExportedHtmlReport? {
        if (html.isNullOrBlank()) return null
        val css = Regex("<style[^>]*>(.*?)</style>", opts).findAll(html).joinToString("\n") { it.groupValues[1] }
        val body = html.replace(Regex("<(script|style|title)[^>]*>.*?</\\1>", opts), "")
        val title = first(body, "<h1[^>]*>(.*?)</h1>")?.let(::text) ?: return null
        val subtitleHtml = first(body, "<div class=\"subtitle\"[^>]*>(.*?)</div>").orEmpty()
        val strong = first(subtitleHtml, "<strong[^>]*>(.*?)</strong>")?.let(::text).orEmpty()
        val subtitle = text(subtitleHtml.replace(Regex("<strong[^>]*>.*?</strong>", opts), ""))
        val tableStart = body.indexOf("<table").let { if (it < 0) body.length else it }
        val boxes = Regex("<div class=\"meta-box\"[^>]*>(.*?)</div>\\s*(?=<table|<div class=\"meta-box\"|<div class=\"footer\"|</body>|$)", opts)
            .findAll(body).toList()
        val table = first(body, "<table[^>]*>(.*?)</table>").orEmpty()
        val thead = first(table, "<thead[^>]*>(.*?)</thead>").orEmpty()
        val tbody = first(table, "<tbody[^>]*>(.*?)</tbody>").orEmpty()
        return ExportedHtmlReport(
            title = title,
            titleColor = cssColor(css, "\\.title", "color"),
            accentColor = cssColor(css, "\\.header", "border-bottom"),
            subtitle = subtitle, subtitleStrong = strong,
            meta = boxes.filter { it.range.first < tableStart }.flatMap { pairs(it.groupValues[1]) },
            headerRows = rows(thead, header = true),
            rows = rows(tbody, header = false),
            totals = boxes.filter { it.range.first > tableStart }.flatMap { pairs(it.groupValues[1]) },
            footer = first(body, "<div class=\"footer\"[^>]*>(.*?)</div>")?.let(::text).orEmpty(),
        )
    }

    private fun rows(section: String, header: Boolean): List<List<ExportedHtmlCell>> =
        Regex("<tr([^>]*)>(.*?)</tr>", opts).findAll(section).map { row ->
            val total = attr(row.groupValues[1], "class")?.split(' ')?.contains("total-row") == true
            Regex("<(th|td)([^>]*)>(.*?)</\\1>", opts).findAll(row.groupValues[2]).map { c ->
                val attrs = c.groupValues[2]
                val style = attr(attrs, "style").orEmpty()
                val inner = c.groupValues[3]
                val content = inner.trim()
                ExportedHtmlCell(
                    text = text(inner),
                    colspan = attr(attrs, "colspan")?.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                    rowspan = attr(attrs, "rowspan")?.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                    align = Regex("text-align:\\s*(center|left|right)").find(style)?.groupValues?.get(1),
                    color = Regex("(?:^|;)\\s*color:\\s*(#[0-9a-fA-F]{6})").find(style)?.groupValues?.get(1)?.let(::hex),
                    bold = header || total || style.contains(Regex("font-weight:\\s*(bold|[6-9]00)")) ||
                        (content.startsWith("<strong", true) && content.endsWith("</strong>", true)),
                    mono = style.contains("monospace"),
                    total = total,
                )
            }.toList()
        }.filter { it.isNotEmpty() }.toList()

    /** `<div><strong>کلید:</strong> مقدار</div>` ⇒ (کلید، مقدار، رنگ `span` درون مقدار)، دونقطه حذف. */
    private fun pairs(box: String): List<ExportedHtmlMeta> =
        Regex("<div[^>]*>(.*?)</div>", opts).findAll(box).map { cell ->
            val inner = cell.groupValues[1]
            val key = first(inner, "<strong[^>]*>(.*?)</strong>")?.let(::text).orEmpty().removeSuffix(":").trim()
            val rest = inner.replaceFirst(Regex("<strong[^>]*>.*?</strong>", opts), "")
            val color = Regex("<span[^>]*style=\"(?:[^\"]*[;\\s])?color:\\s*(#[0-9a-fA-F]{6})", opts).find(rest)?.groupValues?.get(1)?.let(::hex)
            ExportedHtmlMeta(key, text(rest), color)
        }.toList()

    private fun attr(attrs: String, name: String): String? =
        Regex("\\b$name\\s*=\\s*\"([^\"]*)\"", opts).find(attrs)?.groupValues?.get(1)

    private fun cssColor(css: String, selector: String, property: String): Long? =
        Regex("$selector\\s*\\{([^}]*)\\}").find(css)?.groupValues?.get(1)
            ?.let { Regex("(?:^|;)\\s*$property:[^;#]*(#[0-9a-fA-F]{6})").find(it)?.groupValues?.get(1) }?.let(::hex)

    private fun hex(v: String): Long = 0xFF000000L or v.removePrefix("#").toLong(16)

    private fun first(source: String, pattern: String): String? = Regex(pattern, opts).find(source)?.groupValues?.get(1)

    private fun text(fragment: String): String = space.replace(
        tag.replace(fragment, "")
            .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
            .replace("&amp;", "&"),
        " ",
    ).trim()
}
