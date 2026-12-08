package com.maymoney.app.ui.feature.addtransaction

/**
 * یک حساب در انتخابگر درختی: [key] جای آن در فهرست حساب‌های ViewModel، شکلک `picture`، شرح، انتخاب‌شده
 * (`ce === id`)، سنجاق‌شده، و برای حساب بانکی رنگ زمینه/تصویر لوگوی `Pa` ([bankBackground] null یعنی حساب غیربانکی).
 */
class PickerItemUi(
    val key: Int,
    val name: String,
    val picture: String,
    val description: String?,
    val selected: Boolean,
    val pinned: Boolean,
    val bankBackground: Long? = null,
    val bankLogo: ByteArray? = null,
)
