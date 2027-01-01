package com.maymoney.app.data.local.file

import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * B233: قفل هر فایل کوچک بیرون از Room (یک شیء برای هر مسیر در کل فرایند، تا گیرندهٔ پیامک و صفحه‌ها هم‌زمان ننویسند) و نوشتن اتمی
 * (فایل موقت کنار آن + rename؛ خاموشی ناگهانی فایل نیمه‌نوشته نمی‌گذارد).
 */
object FileLocks {
    private val locks = ConcurrentHashMap<String, Any>()

    fun of(file: File): Any = locks.getOrPut(file.absolutePath) { Any() }

    fun writeAtomic(file: File, text: String) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(text, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(text, Charsets.UTF_8)
            tmp.delete()
        }
    }
}
