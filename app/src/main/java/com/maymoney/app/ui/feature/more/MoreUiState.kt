package com.maymoney.app.ui.feature.more

/** وضعیت صفحهٔ فقط-خواندنی «بیشتر و امکانات» (۵g). */
data class MoreUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val name: String = "",
    val subtitle: String = "",
    val avatarEmoji: String = "",
    val avatarColor: String = "emerald",
    val sections: List<MoreSectionUi> = emptyList(),
    /** «My Money · نسخه » (پیش از ارقام). */
    val versionPrefix: String = "",
    /** نسخه با ارقام فارسی (`te`)، مثل «۱.۰.۲». */
    val versionNumber: String = "",
)
