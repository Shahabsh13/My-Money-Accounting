package com.maymoney.app.domain.repository

/**
 * انبار پیوست‌های تصویر سند (فاز C برش C-2): data URL با شناسهٔ `attref:` فقط در انبار خود Native نوشته می‌شود؛ پوشهٔ پیوست‌های
 * WebView (`filesDir/hesabno_attachments`) فقط خوانده می‌شود (پیوست اسناد قدیمی). هرگز به `kv_store` نمی‌نویسد.
 */
interface TransactionAttachmentRepository {
    /** نوشتن [dataUrl] با شناسهٔ [id] در انبار Native؛ true اگر نوشته شد. */
    suspend fun save(id: String, dataUrl: String): Boolean

    /** data URL شناسهٔ [id] (اول انبار Native، سپس فقط‌خواندنی پوشهٔ WebView) یا null. */
    suspend fun read(id: String): String?
}
