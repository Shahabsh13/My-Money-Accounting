package com.maymoney.app.domain.model

/**
 * وضعیت «فیلتر تراکنش» فهرست «دفتر تراکنش‌ها و اسناد» (فاز C، C-1c)؛ همان شیء `yb` در `067-inline.js` (`W` اعمال‌شده و `x` پیش‌نویس
 * برگه/نمای پیشرفتهٔ `F9`). فقط در حافظه است و هرگز ذخیره نمی‌شود. [minAmount]/[maxAmount] متن قالب‌بندی‌شدهٔ کادر (`Ot`) و
 * [startDate]/[endDate] متن انتخابگر بازه (`ul`، مثل `1405/09/10`) هستند. [event] در WebView کادری ندارد ولی در شمارش و فیلتر هست.
 */
data class TransactionAdvancedFilter(
    val income: Boolean = true,
    val expense: Boolean = true,
    val transfer: Boolean = true,
    val cash: Boolean = true,
    val bank: Boolean = true,
    val check: Boolean = true,
    val startDate: String = "",
    val endDate: String = "",
    val receivedFrom: String = "",
    val paidTo: String = "",
    val minAmount: String = "",
    val maxAmount: String = "",
    val description: String = "",
    val project: String = "",
    val member: String = "",
    val event: String = "",
    val hasAttachmentOnly: Boolean = false,
) {
    companion object {
        /** `yb`: همهٔ نوع‌ها و روش‌ها روشن، بقیه خالی. */
        val DEFAULT = TransactionAdvancedFilter()
    }
}
