package com.maymoney.app.domain.model

/** خطاهای «ذخیره میانبر» (`S` در `P9`): عنوان و «پرداخت به/دریافت از» الزامی‌اند؛ B229: «از حساب/به حساب» اختیاری ([from] همیشه false). */
data class ShortcutFormErrors(val name: Boolean, val to: Boolean, val from: Boolean) {
    val any: Boolean get() = name || to || from
}
