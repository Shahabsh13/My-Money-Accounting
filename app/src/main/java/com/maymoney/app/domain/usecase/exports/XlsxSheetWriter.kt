package com.maymoney.app.domain.usecase.exports

/**
 * کتاب کار xlsx تک‌برگه، بایت به بایت همان خروجی `vn.json_to_sheet(rows)` + `vn.book_append_sheet(book, sheet, name)` + `td(book,
 * {bookType: "xlsx", type: "array"})` در SheetJS 0.18.5 (بستهٔ `067-inline.js`) برای ردیف‌های رشته‌ای: سطر سرستون از کلیدها به ترتیب
 * نخستین دیدن، هر مقدار رشته‌ای خانهٔ `t="str"`، کلید ناموجود (null) بی خانه، `ignoredErrors` با همان بازه، و `xml:space="preserve"`
 * مثل `Dt`/`dr` (الگوی `/(^\s|\s$|\n)/` جاوااسکریپت).
 *
 * [rtl]: WebView `sheet["!views"] = [{rightToLeft: true}]` می‌گذارد ولی SheetJS 0.18.5 راست‌به‌چپ را فقط از `book.Workbook.Views[0].RTL`
 * می‌خواند، پس فایل WebView چپ‌به‌راست باز می‌شود (B139). Native با `rtl = true` همان خروجی SheetJS را برای `Workbook.Views[0].RTL`
 * می‌سازد (`<sheetView workbookViewId="0" rightToLeft="1"/>`)؛ `rtl = false` همان بایت‌های WebView (آزمون تفاضلی).
 */
object XlsxSheetWriter {
    const val MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    private const val DECL = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\r\n"

    /** هر ردیف فهرست (کلید، مقدار)؛ مقدار null یعنی کلید با `undefined` (سرستون می‌ماند، خانه نوشته نمی‌شود). */
    fun workbook(sheetName: String, rows: List<List<Pair<String, String?>>>, rtl: Boolean): ByteArray {
        val header = ArrayList<String>()
        rows.forEach { row -> row.forEach { (k, _) -> if (k !in header) header += k } }
        val sheet = sheetXml(header, rows, rtl)
        val parts = listOf(
            "xl/_rels/workbook.xml.rels" to XlsxPackageParts.WORKBOOK_RELS,
            "xl/theme/theme1.xml" to XlsxPackageParts.THEME,
            "xl/styles.xml" to XlsxPackageParts.STYLES,
            "xl/worksheets/sheet1.xml" to sheet,
            "xl/metadata.xml" to XlsxPackageParts.METADATA,
            "xl/workbook.xml" to workbookXml(sheetName),
            "_rels/.rels" to XlsxPackageParts.ROOT_RELS,
            "docProps/app.xml" to appXml(sheetName),
            "docProps/core.xml" to XlsxPackageParts.CORE,
            "[Content_Types].xml" to XlsxPackageParts.CONTENT_TYPES,
        )
        return ZipStoreWriter.write(parts.map { (n, s) -> n to s.encodeToByteArray() })
    }

    /**
     * کتاب کار چندبرگه (`Z$` «خروجی اکسل چندبرگی»): هر برگه (نام، ردیف‌ها) مثل [workbook] و بسته همان ساخت SheetJS برای چند
     * `book_append_sheet` (`sheetN.xml`، شناسه‌های rId برگه‌ها پیش از theme/styles/metadata، `TitlesOfParts` به ترتیب). [rtl] برای همهٔ
     * برگه‌ها (B139).
     */
    fun workbook(sheets: List<Pair<String, List<List<Pair<String, String?>>>>>, rtl: Boolean): ByteArray {
        if (sheets.size == 1) return workbook(sheets[0].first, sheets[0].second, rtl)
        val n = sheets.size
        val rels = DECL + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            (1..n).joinToString("") { "<Relationship Id=\"rId$it\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet$it.xml\"/>" } +
            "<Relationship Id=\"rId${n + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme\" Target=\"theme/theme1.xml\"/>" +
            "<Relationship Id=\"rId${n + 2}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>" +
            "<Relationship Id=\"rId${n + 3}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/sheetMetadata\" Target=\"metadata.xml\"/></Relationships>"
        val sheetOverride = "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
        val types = XlsxPackageParts.CONTENT_TYPES.replace(
            sheetOverride,
            (1..n).joinToString("") { sheetOverride.replace("sheet1.xml", "sheet$it.xml") },
        )
        val book = DECL +
            "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<workbookPr codeName=\"ThisWorkbook\"/><sheets>" +
            sheets.mapIndexed { i, (name, _) -> "<sheet name=\"${escape(name)}\" sheetId=\"${i + 1}\" r:id=\"rId${i + 1}\"/>" }.joinToString("") +
            "</sheets></workbook>"
        val app = DECL +
            "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\" xmlns:vt=\"http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes\">" +
            "<Application>SheetJS</Application><HeadingPairs><vt:vector size=\"2\" baseType=\"variant\"><vt:variant><vt:lpstr>Worksheets</vt:lpstr></vt:variant>" +
            "<vt:variant><vt:i4>$n</vt:i4></vt:variant></vt:vector></HeadingPairs><TitlesOfParts><vt:vector size=\"$n\" baseType=\"lpstr\">" +
            sheets.joinToString("") { "<vt:lpstr>${escape(it.first)}</vt:lpstr>" } + "</vt:vector></TitlesOfParts></Properties>"
        val parts = ArrayList<Pair<String, String>>()
        parts += "xl/_rels/workbook.xml.rels" to rels
        parts += "xl/theme/theme1.xml" to XlsxPackageParts.THEME
        parts += "xl/styles.xml" to XlsxPackageParts.STYLES
        sheets.forEachIndexed { i, (_, rows) ->
            val header = ArrayList<String>()
            rows.forEach { row -> row.forEach { (k, _) -> if (k !in header) header += k } }
            parts += "xl/worksheets/sheet${i + 1}.xml" to sheetXml(header, rows, rtl)
        }
        parts += "xl/metadata.xml" to XlsxPackageParts.METADATA
        parts += "xl/workbook.xml" to book
        parts += "_rels/.rels" to XlsxPackageParts.ROOT_RELS
        parts += "docProps/app.xml" to app
        parts += "docProps/core.xml" to XlsxPackageParts.CORE
        parts += "[Content_Types].xml" to types
        return ZipStoreWriter.write(parts.map { (name, text) -> name to text.encodeToByteArray() })
    }

    private fun sheetXml(header: List<String>, rows: List<List<Pair<String, String?>>>, rtl: Boolean): String {
        val ref = if (header.isEmpty() && rows.isEmpty()) "A1" else "A1:${column(maxOf(header.size, 1) - 1)}${rows.size + 1}"
        val data = StringBuilder()
        if (header.isNotEmpty() || rows.isNotEmpty()) {
            data.append(row(1, header.mapIndexed { c, h -> cell("${column(c)}1", h) }))
            rows.forEachIndexed { r, values ->
                val map = LinkedHashMap<String, String?>()
                values.forEach { (k, v) -> map[k] = v }
                val cells = header.mapIndexedNotNull { c, h -> map[h]?.let { cell("${column(c)}${r + 2}", it) } }
                if (cells.isNotEmpty()) data.append(row(r + 2, cells))
            }
        }
        val view = if (rtl) "<sheetView workbookViewId=\"0\" rightToLeft=\"1\"/>" else "<sheetView workbookViewId=\"0\"/>"
        return DECL +
            "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<dimension ref=\"$ref\"/><sheetViews>$view</sheetViews>" +
            (if (data.isEmpty()) "<sheetData/>" else "<sheetData>$data</sheetData>") +
            "<ignoredErrors><ignoredError numberStoredAsText=\"1\" sqref=\"$ref\"/></ignoredErrors></worksheet>"
    }

    private fun row(r: Int, cells: List<String>): String {
        val content = cells.joinToString("")
        return "<row r=\"$r\"${preserve(content)}>$content</row>"
    }

    private fun cell(ref: String, value: String): String {
        val escaped = escape(value)
        val v = "<v${preserve(escaped)}>$escaped</v>"
        return "<c r=\"$ref\" t=\"str\"${preserve(v)}>$v</c>"
    }

    private fun workbookXml(name: String): String = DECL +
        "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
        "<workbookPr codeName=\"ThisWorkbook\"/><sheets><sheet name=\"${escape(name)}\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>"

    private fun appXml(name: String): String = DECL +
        "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\" xmlns:vt=\"http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes\">" +
        "<Application>SheetJS</Application><HeadingPairs><vt:vector size=\"2\" baseType=\"variant\"><vt:variant><vt:lpstr>Worksheets</vt:lpstr></vt:variant>" +
        "<vt:variant><vt:i4>1</vt:i4></vt:variant></vt:vector></HeadingPairs><TitlesOfParts><vt:vector size=\"1\" baseType=\"lpstr\">" +
        "<vt:lpstr>${escape(name)}</vt:lpstr></vt:vector></TitlesOfParts></Properties>"

    /** `Gk = /(^\s|\s$|\n)/` ⇒ ` xml:space="preserve"`. */
    private fun preserve(content: String): String =
        if (content.isNotEmpty() && (isJsSpace(content.first()) || isJsSpace(content.last()) || '\n' in content)) " xml:space=\"preserve\"" else ""

    /** `\s` جاوااسکریپت. */
    fun isJsSpace(c: Char): Boolean = c == ' ' || c in '\t'..'\r' || c == '\u00a0' || c == '\u1680' || c in '\u2000'..'\u200a' ||
        c == '\u2028' || c == '\u2029' || c == '\u202f' || c == '\u205f' || c == '\u3000' || c == '\ufeff'

    /** `Hs`: `& < > ' "` به موجودیت و نویسه‌های کنترلی (جز `\t`/`\n`) به `_xhhhh_`. */
    fun escape(value: String): String = buildString(value.length) {
        for (c in value) when {
            c == '&' -> append("&amp;")
            c == '<' -> append("&lt;")
            c == '>' -> append("&gt;")
            c == '\'' -> append("&apos;")
            c == '"' -> append("&quot;")
            c.code <= 0x1f && c != '\t' && c != '\n' -> append("_x").append(c.code.toString(16).padStart(4, '0')).append('_')
            else -> append(c)
        }
    }

    /** نام ستون (A…Z، AA…). */
    fun column(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val r = (n - 1) % 26
            sb.insert(0, 'A' + r)
            n = (n - 1) / 26
        }
        return sb.toString()
    }
}
