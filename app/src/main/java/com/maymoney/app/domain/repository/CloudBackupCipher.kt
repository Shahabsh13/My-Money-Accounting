package com.maymoney.app.domain.repository

/**
 * N20: رمزگذاری اختیاری پشتیبان ابری با **همان قالب** پشتیبان رمزگذاری‌شدهٔ موجود (`hesabno-encrypted-backup` نسخهٔ ۱، اسکریپت 203:
 * PBKDF2-HMAC-SHA256 ۳۱۰٬۰۰۰ دور + AES-256-GCM، `entries` کلیدهای `hesabno:`) و اثر انگشت محتوای پشتیبان (بی زمان ساخت).
 */
interface CloudBackupCipher {
    fun isEncrypted(text: String): Boolean

    /** متن JSON پشتیبان My Money ⇒ پاکت رمزگذاری‌شده. */
    fun encrypt(backupText: String, passphrase: String): String

    /** پاکت ⇒ متن JSON پشتیبان My Money (همان قالب «دانلود فایل پشتیبان»)؛ رمز نادرست/قالب نامعتبر ⇒ [WrongPassphrase]. */
    fun decrypt(encryptedText: String, passphrase: String): String

    /** اثر انگشت دادهٔ پشتیبان (بی `exportDate`/`timestamp`)؛ دو پشتیبان با دادهٔ یکسان اثر یکسان دارند. */
    fun fingerprint(backupText: String): String

    class WrongPassphrase : Exception("wrong passphrase or damaged encrypted backup")
}
