package com.maymoney.app.domain.repository

/** لوگوهای رسمی بانک‌ها (`window.__HESABNO_OFFICIAL_BANK_LOGOS`) با کلید نام کوتاه. */
interface BankLogoRepository {
    /** بایت‌های تصویر لوگوی [shortName] یا null. */
    suspend fun logo(shortName: String): ByteArray?

    /** کلیدهای لوگوها به ترتیب فایل (`Object.keys(window.__HESABNO_OFFICIAL_BANK_LOGOS)`؛ لایه‌های 164/190). */
    suspend fun keys(): List<String> = emptyList()
}
