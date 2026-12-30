package com.maymoney.app.domain.model

/** نتیجهٔ `i$`: صندوق تازه (null = بی‌تغییر، چیزی نوشته نمی‌شود) و پیامک‌های افزوده به ترتیب ورود. */
data class SmsIngest(val inbox: List<BankSms>?, val added: List<BankSms>)
