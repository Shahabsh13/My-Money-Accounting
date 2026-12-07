package com.maymoney.app.domain.model

/** نشانهٔ مربع ردیف «آخرین تراکنش‌ها» پس از اسکریپت‌های 189، 069 و 106. */
sealed interface RecentIcon {
    /** شکلک یا متن (`picture` سرفصل، 🏦، 💵، 📄، 📑، 🛍️). */
    data class Glyph(val text: String) : RecentIcon

    /** لوگوی وام (068). */
    data object Loan : RecentIcon

    /** لوگوی رسمی بانک [shortName] با بایت‌های تصویر [logo]. */
    class Bank(val shortName: String, val logo: ByteArray) : RecentIcon
}
