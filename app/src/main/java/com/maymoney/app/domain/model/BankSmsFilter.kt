package com.maymoney.app.domain.model

/** فیلترهای صندوق «پیامبانک هوشمند» به ترتیب WebView (`all`، `unregistered`، `expense`، `income`). */
enum class BankSmsFilter(val id: String, val label: String) {
    ALL("all", "همه"),
    UNREGISTERED("unregistered", "آماده ثبت"),
    EXPENSE("expense", "برداشت"),
    INCOME("income", "واریز"),
}
