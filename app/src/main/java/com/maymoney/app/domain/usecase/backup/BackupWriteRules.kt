package com.maymoney.app.domain.usecase.backup

import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.model.ExportedFileDraft
import com.maymoney.app.domain.usecase.exports.ExportFileRules

/**
 * متن‌ها، نام فایل‌ها و رکوردهای نوشتن‌های پنجرهٔ «پشتیبان‌گیری و بازیابی داده‌ها» (`vq` در 067 + 108/205/217)، برش پشتیبان‌گیری نسخهٔ
 * نصبی (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸). متن‌ها دقیقاً همان WebView‌اند جز جاهایی که با شمارهٔ B گفته شده.
 */
object BackupWriteRules {
    const val JSON_MIME = "application/json"
    const val TOAST_JSON_SAVED = "فایل پشتیبان کامل سیستم (JSON) با موفقیت ذخیره شد ✓"
    const val TOAST_JSON_FAILED = "ذخیرهٔ فایل پشتیبان انجام نشد؛ دوباره تلاش کنید."
    const val TOAST_EXCEL = "فایل اکسل جامع کلیه اطلاعات آماده و ذخیره شد ✓"
    const val TOAST_EXCEL_FAILED = "خطا در ایجاد خروجی اکسل."
    const val TOAST_ANALYZE_ERROR = "خطا در تحلیل ساختار فایل پشتیبان."
    const val TOAST_NO_DOCUMENTS =
        "هیچ سند مالی قابل تشخیصی در فایل یافت نشد. لطفاً فایل خروجی اکسل، دیتابیس یا بک‌آپ پارمیس انتخاب کنید."

    /** B149: فقط پشتیبان JSON My Money در Native بازیابی می‌شود (WebView اکسل و پارمیس را هم آنالیز می‌کند؛ هنوز بومی نشده). */
    const val NATIVE_JSON_ONLY =
        "در این نسخه فقط فایل پشتیبان JSON خود My Money بازیابی می‌شود؛ ورود از اکسل و پارمیس (.par) هنوز فعال نیست."

    /** پرسش `window.confirm` جایگزینی کامل (`Te`). */
    fun replacePrompt(accounts: Int, documents: Int): String =
        "جایگزینی کامل، داده‌های فعلی را پاک و داده‌های فایل را جایگزین می‌کند. اکنون $accounts سرفصل و $documents سند دارید. " +
            "پیش از ادامه یک نقطهٔ بازگشت پایدار ساخته شود؛ آیا ادامه می‌دهید؟"

    /** B151 (تأیید صریح): ادغام در WebView بی پرسش اعمال می‌شود؛ متن Native. */
    fun mergePrompt(documents: Int): String =
        "${ExportFileRules.te(documents.toString())} سند فایل به اسناد فعلی افزوده می‌شود و سرفصل‌های تازهٔ انتخاب‌شده ساخته می‌شوند. آیا ادامه می‌دهید؟"

    const val SNAPSHOT_FAILED = "نقطهٔ بازگشت ساخته نشد؛ جایگزینی لغو شد و داده‌های فعلی حفظ شدند."

    // «ریست برنامه» (108)
    const val RESET_BACKUP_FAILED = "تهیه فایل پشتیبان انجام نشد؛ برای جلوگیری از حذف اطلاعات، ریست لغو شد."
    const val RESET_BACKUP_CONFIRM =
        "فایل پشتیبان برای دریافت آماده شد. فقط پس از اطمینان از کامل‌شدن دانلود ادامه دهید. آیا برنامه ریست شود؟"
    const val PIN_TITLE = "تأیید ریست با PIN"
    const val PIN_SUBTITLE = "برای ادامه، PIN فعال برنامه را وارد کنید."
    const val PIN_SHORT = "لطفاً PIN چهاررقمی را وارد کنید."
    const val PIN_WRONG = "PIN واردشده درست نیست؛ ریست انجام نشد."
    const val SAFETY_BUTTON = "بازگرداندن داده‌های قبل از آخرین ریست"

    // درایو (067 + `MainActivity`)
    const val DRIVE_FILE = "MyMoney-GoogleDrive-Backup.json"
    const val TOAST_DRIVE_SYNCED = "پشتیبان ابری در گوگل درایو به‌روزرسانی شد ✓"
    const val TOAST_DRIVE_SYNC_NATIVE = "با گوگل درایو همگام‌سازی شد ✓"
    const val TOAST_DRIVE_ERROR = "خطا در ارتباط با گوگل درایو."
    const val TOAST_DRIVE_DISCONNECTED = "اتصال فعلی گوگل درایو قطع شد."
    const val TOAST_DRIVE_PICKER = "امکان باز کردن انتخابگر گوگل درایو وجود ندارد"
    const val TOAST_DRIVE_RECEIVED = "فایل پشتیبان از گوگل درایو دریافت و بررسی شد ✓"
    const val DRIVE_READ_ERROR = "خطا در خواندن فایل پشتیبان از گوگل درایو."
    const val DRIVE_MISSING = "فایل پشتیبان ابری در مسیر متصل‌شده یافت نشد. لطفاً دکمه انتخاب فایل از گوگل درایو را بزنید."
    const val DRIVE_UNAVAILABLE_TITLE = "گوگل درایو در دسترس نیست"
    const val DRIVE_UNAVAILABLE_TEXT =
        "سایت درایو را باز کنید و فایل پشتیبان را دانلود کنید؛ سپس به برنامه برگردید و «انتخاب فایل پشتیبان» را بزنید."

    /** نام فایل `Q$`: `My-Money-Backup-<سال>-<ماه>-<روز>_<ساعت>-<دقیقه>-<ثانیه>.json` (تقویم شمسی تهران، رقم لاتین). */
    fun manualFilename(stamp: BackupStamp): String = "My-Money-Backup-${stamp.fileStamp}.json"

    /** رکورد `Q$` در بایگانی (فقط پس از ذخیرهٔ موفق؛ [savedName] نامی که پنجرهٔ ذخیره برگرداند). */
    fun manualRecord(stamp: BackupStamp, filename: String, bytes: Int, accounts: Int, documents: Int): ExportedFileDraft = ExportedFileDraft(
        ExportFileRules.id(stamp.timestamp), "فایل پشتیبان کامل سیستم (JSON)", filename, "json", "backup", stamp.createdAt, stamp.timestamp,
        ExportFileRules.sizeLabel(bytes.toLong()), null, null,
        listOf(
            "تراکنش‌ها" to "${ExportFileRules.te(documents.toString())} سند",
            "حساب‌ها" to "${ExportFileRules.te(accounts.toString())} سرفصل",
            "نسخه پشتیبان" to "v5.0",
        ),
        documents + accounts,
    )

    private val BANKS = listOf("سامان", "ملت", "ملی", "صادرات", "تجارت", "سپه", "پاسارگاد", "پارسیان", "کشاورزی", "مسکن", "آینده", "بلوبانک", "بلو", "رسالت", "رفاه")

    /** شرط «معادل‌سازی هوشمند» (`J`) برای نام‌های trim/کوچک‌شده: برابر، شامل یکدیگر، یا هر دو نام یک بانک را دارند. */
    fun similarAccount(fileName: String, existing: String): Boolean =
        existing == fileName || existing.contains(fileName) || fileName.contains(existing) || BANKS.any { fileName.contains(it) && existing.contains(it) }

    /** `normalizePin` 108: رقم فارسی/عربی ⇒ لاتین، فقط رقم، حداکثر ۴. */
    fun normalizePin(value: String): String = buildString {
        for (c in value) when (c) {
            in '۰'..'۹' -> append('0' + (c - '۰'))
            in '٠'..'٩' -> append('0' + (c - '٠'))
            in '0'..'9' -> append(c)
        }
    }.take(4)

    /** `requestResetPin`: PIN لازم است فقط با `lock === "true"` و PIN ذخیره‌شدهٔ ۴رقمی. */
    fun pinRequired(lock: String?, pin: String?): Boolean = lock == "true" && pin != null && Regex("^\\d{4}$").matches(pin)

    /** خطای PIN یا null (درست). */
    fun pinError(entered: String, stored: String): String? = when {
        entered.length != 4 -> PIN_SHORT
        entered != stored -> PIN_WRONG
        else -> null
    }
}
