package com.maymoney.app.domain.model

/** N30: نتیجهٔ دانلود APK: [Done] مسیر فایل کامل با اندازهٔ درست؛ [Failed] پیام نرم فارسی (شبکه/VPN، اندازهٔ نادرست، فضا). */
sealed interface UpdateDownload {
    data class Done(val path: String) : UpdateDownload

    data class Failed(val message: String) : UpdateDownload
}
