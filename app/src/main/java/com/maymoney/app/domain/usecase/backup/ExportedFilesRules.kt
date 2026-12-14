package com.maymoney.app.domain.usecase.backup

import com.maymoney.app.domain.model.ExportedFileBadge
import com.maymoney.app.domain.model.ExportedFileRecord
import com.maymoney.app.domain.model.ExportedFileTab
import com.maymoney.app.domain.model.ExportedFilesView

/**
 * قواعد صفحهٔ «فایل‌های خروجی و بایگانی گزارش‌ها» (`yq`، بند ۷) با اصلاح اشکال‌های WebView فقط در Native (ممیزی بند ۷):
 * - زبانه: `l !== "all" && fileType !== l` حذف؛ جست‌وجو: `toLowerCase().includes` در عنوان، نام فایل و تاریخ ایجاد. WebView
 *   با قلمی بی‌`title`/`filename`/`createdAt` `TypeError` می‌دهد و صفحه سفید می‌شود؛ Native فیلد گم‌شده را "" می‌گیرد.
 * - شمارنده‌های زبانه و «N فایل ذخیره‌شده»: WebView همیشه «۰» نشان می‌دهد (لایهٔ یکسان‌سازی ارقام گرهٔ متن React را جابه‌جا
 *   می‌کند و به‌روزرسانی گم می‌شود)؛ Native شمار واقعی.
 * - نشان: WebView هر غیراکسل را «پی‌دی‌اف PDF» می‌زند، حتی پشتیبان JSON؛ Native برای `fileType === "json"` یا
 *   `reportType === "backup"` نشان «پشتیبان JSON» (بنفش؛ پیشنهاد موقت، پرسش صاحب پروژه).
 */
object ExportedFilesRules {
    fun view(files: List<ExportedFileRecord>, tab: ExportedFileTab, query: String): ExportedFilesView {
        val needle = query.lowercase()
        val visible = files.filter { f ->
            when (tab) {
                ExportedFileTab.ALL -> true
                ExportedFileTab.EXCEL -> f.fileType == "excel"
                ExportedFileTab.PDF -> f.fileType == "pdf"
            } && (
                query.isEmpty() ||
                    f.title.orEmpty().lowercase().contains(needle) ||
                    f.filename.orEmpty().lowercase().contains(needle) ||
                    f.createdAt.orEmpty().lowercase().contains(needle)
                )
        }
        return ExportedFilesView(
            allCount = files.size,
            excelCount = files.count { it.fileType == "excel" },
            pdfCount = files.count { it.fileType == "pdf" },
            visible = visible,
            hasAny = files.isNotEmpty(),
        )
    }

    /** نشان قلم (Native)؛ WebView: اکسل یا «پی‌دی‌اف PDF». */
    fun badge(file: ExportedFileRecord): ExportedFileBadge = when {
        file.fileType == "excel" -> ExportedFileBadge.EXCEL
        file.fileType == "json" || file.reportType == "backup" -> ExportedFileBadge.BACKUP_JSON
        else -> ExportedFileBadge.PDF
    }

    /** نشان WebView (سند رفتار؛ اشکال پشتیبان JSON با نشان PDF). */
    fun webViewBadge(file: ExportedFileRecord): ExportedFileBadge =
        if (file.fileType == "excel") ExportedFileBadge.EXCEL else ExportedFileBadge.PDF
}
