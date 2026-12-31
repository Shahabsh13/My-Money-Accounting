package com.maymoney.app.ui.feature.addtransaction

/** یک ردیف بخش مبدأ/مقصد فرم سند مرکب: [name] null یعنی دکمهٔ «+ انتخاب …» ([placeholder])؛ [removable] سطل «حذف این ردیف». کد حساب نشان داده نمی‌شود (B197). */
data class CompoundLegUi(
    val id: String,
    val name: String?,
    val picture: String?,
    val amountText: String,
    val placeholder: String,
    val removable: Boolean,
)
