package com.maymoney.app.data.repository

import com.maymoney.app.domain.repository.TransactionAttachmentRepository
import com.maymoney.app.domain.usecase.transactions.AttachmentRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * انبار پیوست‌های تصویر سند (فاز C، C-2): هر پیوست یک فایل `<id>.dat` (data URL با UTF-8) در [nativeDir] (پوشهٔ خود Native، مثلاً
 * `filesDir/native_attachments`). خواندن اول [nativeDir] و سپس **فقط‌خواندنی** [webViewDir] (`filesDir/hesabno_attachments` که پل
 * WebView می‌نویسد) را می‌گردد؛ پوشهٔ WebView و `kv_store` هرگز نوشته نمی‌شوند. نوشتن با فایل موقت و جابه‌جایی است.
 */
class TransactionAttachmentRepositoryImpl(
    private val nativeDir: File,
    private val webViewDir: File?,
) : TransactionAttachmentRepository {
    override suspend fun save(id: String, dataUrl: String): Boolean = withContext(Dispatchers.IO) {
        val safe = AttachmentRules.sanitizeId(id)
        if (safe.isEmpty() || !dataUrl.startsWith("data:")) return@withContext false
        runCatching {
            if (!nativeDir.exists()) nativeDir.mkdirs()
            val target = File(nativeDir, "$safe.dat")
            if (target.exists() && target.readText(Charsets.UTF_8) == dataUrl) return@runCatching true
            val temp = File(nativeDir, "$safe.tmp")
            temp.writeText(dataUrl, Charsets.UTF_8)
            if (target.exists()) target.delete()
            temp.renameTo(target) && target.readText(Charsets.UTF_8) == dataUrl
        }.getOrDefault(false)
    }

    override suspend fun read(id: String): String? = withContext(Dispatchers.IO) {
        val safe = AttachmentRules.sanitizeId(id)
        if (safe.isEmpty()) return@withContext null
        for (dir in listOfNotNull(nativeDir, webViewDir)) {
            val file = File(dir, "$safe.dat")
            if (file.isFile && file.length() > 0) {
                val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
                if (text != null && text.startsWith("data:")) return@withContext text
            }
        }
        null
    }
}
