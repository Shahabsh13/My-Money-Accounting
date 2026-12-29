package com.maymoney.app.domain.model

/** نگهبان «بازگشایی مجدد سال مالی» (B129): [message] null یعنی مجاز؛ وگرنه دکمه غیرفعال است و این متن فارسی زیر آن دیده می‌شود. */
data class FiscalReopenCheck(val message: String?) {
    val allowed: Boolean get() = message == null
}
