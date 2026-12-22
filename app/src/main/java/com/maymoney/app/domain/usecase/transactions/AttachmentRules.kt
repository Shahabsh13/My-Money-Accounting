package com.maymoney.app.domain.usecase.transactions

/**
 * پیوست تصویر سند («تصویر فیش / سند پیوست»، فاز C برش C-2) مثل `000a-hesabno-storage-write-guard.js`: شناسهٔ محتوایی
 * `computeAttachmentId` (`att_<طول به مبنای ۳۶>_<h1><h2>`)، مرجع `attref:<id>`، `sanitizeAttId` و آستانه/ابعاد فشرده‌سازی
 * `compressDataUrl` (بیشینهٔ ۱۰۰۰px، کیفیت ۰٫۷۲، فقط وقتی data URL بیش از ۶۰٬۰۰۰ نویسه است و نتیجه کوتاه‌تر شود).
 *
 * **اصلاح فقط Native (B66):** هنگام ویرایش سندی که `attref:` آن در حافظه پیدا نمی‌شود، `resolveAttachment` پیکسل شفاف
 * برمی‌گرداند و ذخیرهٔ فرم همان پیکسل را پیوست تازه می‌کند (مرجع اصلی از دست می‌رود)؛ Native مرجع حل‌نشده را دست‌نخورده نگه می‌دارد
 * ([formAttachment]).
 */
object AttachmentRules {
    const val PREFIX = "attref:"
    const val MAX_DIMENSION = 1000
    const val QUALITY = 0.72f
    const val MIN_CHARS_TO_COMPRESS = 60000
    const val TRANSPARENT_PIXEL = "data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7"

    /** برچسب پیوست بارشده از سند (`le("تصویر ضمیمه سند")`). */
    const val LOADED_LABEL = "تصویر ضمیمه سند"

    fun isRef(value: String?): Boolean = value != null && value.startsWith(PREFIX)

    /** `sanitizeAttId`: بدون پیشوند، فقط `[A-Za-z0-9_-]`، حداکثر ۸۰ نویسه. */
    fun sanitizeId(raw: String?): String {
        var s = (raw ?: "").trim()
        if (s.startsWith(PREFIX)) s = s.substring(PREFIX.length)
        s = s.filter { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '-' }
        return if (s.length > 80) s.substring(0, 80) else s
    }

    /** `computeAttachmentId`: دو درهم‌سازی ۳۲ بیتی روی همهٔ واحدهای UTF-16 متن. */
    fun computeId(dataUrl: String): String {
        var h1 = 0x811c9dc5.toInt()
        var h2 = 0x01000193
        for (i in dataUrl.indices) {
            val c = dataUrl[i].code
            h1 = h1 xor c
            h1 *= 0x01000193
            h2 = h2 xor ((c + i) and 0xff)
            h2 *= 0x85ebca6b.toInt()
        }
        return "att_" + dataUrl.length.toString(36) + "_" + unsigned36(h1) + unsigned36(h2)
    }

    private fun unsigned36(value: Int): String = java.lang.Long.toString(value.toLong() and 0xffffffffL, 36)

    /** مرجع ذخیره‌شدهٔ data URL [dataUrl] (`saveAttachment` بی شناسهٔ ترجیحی). */
    fun refFor(dataUrl: String): String = PREFIX + computeId(dataUrl.trim())

    /** `compressDataUrl` فقط تصویر غیر SVG بزرگ‌تر از آستانه را فشرده می‌کند. */
    fun shouldCompress(dataUrl: String): Boolean =
        dataUrl.startsWith("data:image/") && !dataUrl.startsWith("data:image/svg") && dataUrl.length > MIN_CHARS_TO_COMPRESS

    /** ابعاد پس از کوچک‌سازی (`maxDim` با `Math.round`، حداقل ۱). */
    fun scaledSize(width: Int, height: Int): Pair<Int, Int> {
        if (width <= MAX_DIMENSION && height <= MAX_DIMENSION) return width to height
        return if (width >= height) {
            MAX_DIMENSION to maxOf(1, Math.round(height.toDouble() * MAX_DIMENSION / width).toInt())
        } else {
            maxOf(1, Math.round(width.toDouble() * MAX_DIMENSION / height).toInt()) to MAX_DIMENSION
        }
    }

    /**
     * وضعیت فرم برای پیوست ذخیره‌شدهٔ [stored]: `(preview, label)` مثل اثر ویرایش (`data:`/`attref:` ⇒ تصویر و «تصویر ضمیمه سند»،
     * وگرنه بی تصویر با برچسب همان متن). [resolved] محتوای حل‌شدهٔ مرجع (null یعنی پیدا نشد ⇒ بی پیش‌نمایش؛ B66).
     */
    fun formAttachment(stored: String?, resolved: String?): Pair<String?, String> {
        val value = stored.orEmpty()
        return when {
            value.startsWith("data:") -> value to LOADED_LABEL
            isRef(value) -> resolved?.takeIf { it.startsWith("data:") } to LOADED_LABEL
            else -> null to value
        }
    }

    /**
     * مقدار نهایی `attachment` پیش‌نویس فرم: data URL تازه ⇒ `attref:` آن پس از ذخیره با [save] (`__hesabnoSaveAttachment`)؛ بقیه
     * (null = بی‌تغییر، "" = حذف، مرجع/نام موجود) همان می‌مانند (B66).
     */
    fun finalValue(draftValue: String?, save: (String) -> String): String? =
        if (draftValue != null && draftValue.startsWith("data:")) save(draftValue.trim()) else draftValue
}
