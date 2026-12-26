package com.maymoney.app.ui.feature.settings

/**
 * نمای برگهٔ «جداسازی ارقام» (`Oq` بی بخش واحد پول، تصمیم ۳؛ فاز C، C-8). در WebView برگه (با بخش واحد پول) همیشه لایهٔ
 * تمام‌صفحهٔ 210 است؛ Native هم تمام‌صفحه می‌کشد.
 */
data class NumberFormatDialogUi(
    val title: String,
    val subtitle: String,
    val previewLabel: String,
    val preview: String,
    val section: String,
    val choices: List<NumberFormatChoiceUi>,
    val cancel: String,
    val save: String,
)
