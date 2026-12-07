package com.maymoney.app.domain.model

/** نشانهٔ کارت تراکنش: لوگوی بانک (`yk`/`Pa`)، شکلک (`Ee`) یا آیکون نوع سند. */
sealed interface TransactionListIcon {
    /** لوگوی رسمی بانک (بایت‌های تصویر) با رنگ زمینه. */
    class Bank(val shortName: String, val logo: ByteArray?, val background: Long) : TransactionListIcon

    /** شکلک (`picture` سرفصل یا قاعدهٔ متنی `Ee`). */
    data class Emoji(val text: String) : TransactionListIcon

    /** آیکون پیش‌فرض نوع سند. */
    data class Kind(val kind: RecentKind, val compound: Boolean) : TransactionListIcon
}
