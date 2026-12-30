package com.maymoney.app.domain.usecase.payambank

import kotlinx.coroutines.sync.Mutex

/**
 * قفل سراسری فرایند برای خواندن-و-نوشتن صندوق `bank_sms` از چند جا هم‌زمان (B175): گیرندهٔ پیامک با برنامهٔ بسته/باز، «دریافت از
 * گوشی» و آموزش نمونه. بی آن دو پیامک هم‌زمان هر دو صندوق کهنه را می‌خواندند و یکی دیگری را پاک می‌کرد یا تکراری ثبت می‌شد.
 */
object BankSmsInboxLock {
    val mutex: Mutex = Mutex()
}
