package com.maymoney.app.ui.feature.addtransaction

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import java.io.ByteArrayOutputStream

/**
 * «انتخاب تصویر» فرم سند (فاز C، C-2) مثل `__hesabnoReadAndCompressImage` + `compressDataUrl` (000a): فایل انتخاب‌شده data URL
 * می‌شود و اگر [AttachmentImagePolicy.shouldCompress] (بیش از ۶۰٬۰۰۰ نویسه) با بیشینهٔ ۱۰۰۰px و کیفیت ۰٫۷۲ به JPEG فشرده می‌شود
 * (فقط وقتی نتیجه کوتاه‌تر است). هیچ نوشتنی ندارد؛ ذخیره در انبار Native هنگام ثبت سند انجام می‌شود.
 */
object AttachmentImageReader {
    /** `(نام فایل، data URL)` یا null وقتی خوانده نشد. */
    fun read(context: Context, uri: Uri, policy: AttachmentImagePolicy): Pair<String, String>? = runCatching {
        val resolver = context.contentResolver
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment.orEmpty()
        val mime = resolver.getType(uri) ?: "image/jpeg"
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val dataUrl = "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        name to compress(dataUrl, bytes, policy)
    }.getOrNull()

    /** `compressDataUrl`: فقط تصویر غیر SVG بزرگ؛ نتیجهٔ بلندتر کنار گذاشته می‌شود. */
    fun compress(dataUrl: String, bytes: ByteArray, policy: AttachmentImagePolicy): String {
        if (!policy.shouldCompress(dataUrl)) return dataUrl
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return dataUrl
        val (w, h) = policy.scaledSize(bitmap.width, bitmap.height)
        val scaled = if (w != bitmap.width || h != bitmap.height) Bitmap.createScaledBitmap(bitmap, w, h, true) else bitmap
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, (policy.quality * 100).toInt(), out)
        val compressed = "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        return if (compressed.length < dataUrl.length) compressed else dataUrl
    }
}
