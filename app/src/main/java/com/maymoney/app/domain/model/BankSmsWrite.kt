package com.maymoney.app.domain.model

/** نتیجهٔ یک نوشتن صندوق پیامبانک: صندوق تازه (null = بی‌تغییر، چیزی نوشته نمی‌شود) و پیام کوتاه (null = بی‌پیام). */
data class BankSmsWrite(val inbox: List<BankSms>?, val toast: String?)
