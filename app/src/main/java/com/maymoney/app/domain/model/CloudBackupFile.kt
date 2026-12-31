package com.maymoney.app.domain.model

/** N20: یک فایل پشتیبان در پوشهٔ پنهان برنامه در گوگل درایو (`appDataFolder`): شناسهٔ درایو، نام، زمان تغییر (میلی‌ثانیه) و اندازه. */
data class CloudBackupFile(val id: String, val name: String, val modifiedMillis: Long, val sizeBytes: Long)
