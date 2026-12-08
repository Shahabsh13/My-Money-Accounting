package com.maymoney.app.ui.feature.addtransaction

/**
 * وضعیت انتخابگر درختی حساب (پورت `Mr` WebView، ۵ه-۱): عنوان (برچسب ردیف فرم)، زبانه‌های گروه، متن جست‌وجو،
 * «N سرفصل/حساب»، سنجاق‌شده‌ها با «N / ۱۵»، و سرگروه‌های درختی (هزینه/درآمد) یا فهرست ساده. [groupLabel] برچسب
 * گروه فعال برای دکمه‌های «افزودن … به «…» +».
 */
data class AccountPickerUiState(
    val title: String,
    val tabs: List<PickerTabUi>,
    val query: String,
    val countText: String,
    val pinnedCountText: String,
    val pinned: List<PickerItemUi>,
    val hierarchical: Boolean,
    val parents: List<PickerParentUi>,
    val flat: List<PickerItemUi>,
    val groupLabel: String,
)
