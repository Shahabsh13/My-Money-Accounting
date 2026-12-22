package com.maymoney.app.ui.feature.addtransaction

/**
 * قاعدهٔ فشرده‌سازی تصویر پیوست (`compressDataUrl` در 000a) که [AddTransactionViewModel.attachmentPolicy] از قواعد دامنه می‌سازد و
 * [AttachmentImageReader] به کار می‌برد: [shouldCompress] برای data URL، [scaledSize] ابعاد پس از کوچک‌سازی و [quality] کیفیت JPEG.
 */
class AttachmentImagePolicy(
    val shouldCompress: (String) -> Boolean,
    val scaledSize: (Int, Int) -> Pair<Int, Int>,
    val quality: Float,
)
