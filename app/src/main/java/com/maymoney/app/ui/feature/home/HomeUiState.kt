package com.maymoney.app.ui.feature.home

/**
 * وضعیت صفحهٔ خانه (فقط-خواندنی). [hero] تا پایان بارگذاری null است؛ [hidden] همان دکمهٔ چشم است که مثل
 * WebView فقط در همین نشست نگه داشته می‌شود.
 */
data class HomeUiState(
    val greetingName: String = "کاربر",
    val dateLabel: String = "",
    val hidden: Boolean = false,
    val hero: HomeHeroUi? = null,
    val errorMessage: String? = null,
)
