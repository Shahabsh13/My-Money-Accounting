package com.maymoney.app.domain.model

/** ردیف‌های صفحهٔ «تنظیمات پایه» به ترتیب WebView؛ [webId] شناسهٔ DOM ردیف (`setting-row-*`) در 067. */
enum class SettingsRowKind(val webId: String) {
    HOME_WIDGETS("setting-row-home"),
    SECURITY("setting-row-security"),
    NOTIFICATIONS("setting-row-notifications"),
    NUMBER_FORMAT("setting-row-currency-format"),
}
