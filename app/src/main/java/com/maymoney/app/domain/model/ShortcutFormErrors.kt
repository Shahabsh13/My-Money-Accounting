package com.maymoney.app.domain.model

/** خطاهای «ذخیره میانبر» (`S` در `P9`): عنوان، «پرداخت به/دریافت از» و «از حساب/به حساب» الزامی‌اند. */
data class ShortcutFormErrors(val name: Boolean, val to: Boolean, val from: Boolean) {
    val any: Boolean get() = name || to || from
}
