package com.maymoney.app.domain.model

/**
 * یک سرفصل در ورودی خروجی «گزارش مانده حساب‌ها» (`X$`/`K$`): همهٔ سرفصل‌ها به ترتیب، با [balance] = ماندهٔ همان صفحه (Native: پایان
 * بازه، B33؛ مبلغ نامعتبر ۰ مثل `m.balance || 0`). [groupName] کلید `groupName` خود سرفصل اگر بود.
 */
data class BalanceExportAccount(
    val code: String?,
    val name: String?,
    val group: String?,
    val groupName: String?,
    val nature: String?,
    val balance: Long,
)
