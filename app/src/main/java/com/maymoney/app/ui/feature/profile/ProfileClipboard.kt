package com.maymoney.app.ui.feature.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/**
 * کپی کد کاربر در کلیپ‌بورد اندروید (جای `navigator.clipboard.writeText` در `Gq`). برخلاف WebView که شکست promise را نمی‌گیرد
 * و باز هم «کپی شد» نشان می‌دهد (B9)، این تابع فقط وقتی `setPrimaryClip` بی‌خطا انجام شد true می‌دهد.
 */
object ProfileClipboard {
    fun copy(context: Context, text: String): Boolean = runCatching {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("user code", text))
    }.isSuccess
}
