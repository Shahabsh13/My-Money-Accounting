package com.maymoney.app.domain.model

/** جای یک بخش در متن اصلی پیامک: نویسه‌های [start] تا پیش از [end]. */
data class SmsFieldSpan(val start: Int, val end: Int)
