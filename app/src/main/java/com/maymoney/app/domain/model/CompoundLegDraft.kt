package com.maymoney.app.domain.model

/**
 * یک ردیف بخش «مبدأ» یا «مقصد» فرم سند مرکب (`Ie`/`Re` در `Vq`، `067-inline.js`): [id] شناسهٔ ردیف (`src-1`، `dst-…`)،
 * [account] سرفصل انتخاب‌شده (null یعنی «+ انتخاب …»)، [amount] ارقام مبلغ (۰ یعنی خالی) و [description] شرح ردیف که فرم
 * ورودی ندارد ولی از سند موجود بار می‌شود و با `trim` ذخیره می‌شود.
 */
data class CompoundLegDraft(
    val id: String,
    val account: Account?,
    val amount: Long,
    val description: String = "",
)
