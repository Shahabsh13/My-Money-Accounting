package com.maymoney.app.domain.model

/**
 * متن‌های ثابت «تنظیمات صفحه اول» (`jk`)، منوی «…» ویجت خانه (`fc`/`ce`) و دکمهٔ تم سربرگ (فاز C، برش C-8b). در مدل دامنه‌اند تا
 * لایهٔ ui (دیالوگ و منو) بی وابستگی به use case همان متن‌ها را بخواند؛ [com.maymoney.app.domain.usecase.home.HomeWidgetSettingsRules]
 * همین‌ها را بازنشر می‌کند.
 */
object HomeWidgetsText {
    const val TITLE = "تنظیمات صفحه اول"
    const val SUBTITLE = "مدیریت بخش‌ها و ترتیب نمایش داشبورد"
    const val HINT = "ویجت‌های فعال را با کشیدن آیکون مرتب کنید"
    const val RESET = "پیش‌فرض"
    const val RESET_TITLE = "بازنشانی به چیدمان اولیه"
    const val ACTIVE_TITLE = "ویجت‌های فعال در داشبورد"
    const val ACTIVE_HINT = "به ترتیب نمایش"
    const val ACTIVE_EMPTY = "هیچ ویجتی در داشبورد فعال نیست. از بخش پایین ویجت اضافه کنید."
    const val DIVIDER = "سایر ویجت‌ها"
    const val INACTIVE_TITLE = "سایر ویجت‌ها (غیرفعال)"
    const val INACTIVE_HINT = "جهت افزودن لمس کنید"
    const val INACTIVE_EMPTY = "تمام ویجت‌های موجود در داشبورد فعال هستند."
    const val ADD = "افزودن"
    const val SAVE = "تأیید و ذخیره تنظیمات"
    const val DRAG_TITLE = "برای جابجایی نگه دارید و بکشید"
    const val UP_TITLE = "انتقال به بالا"
    const val DOWN_TITLE = "انتقال به پایین"
    const val REMOVE_TITLE = "حذف از داشبورد و انتقال به لیست پایین"
    const val ADD_TITLE = "افزودن به داشبورد"

    /** پیام «پیش‌فرض» (`V`). */
    const val TOAST_RESET = "چیدمان ویجت‌ها به حالت پیش‌فرض بازنشانی شد."

    /** پیام پایانی «تأیید و ذخیره تنظیمات» (`X`: پس از پیام `onSave`، پس همان دیده می‌شود). */
    const val TOAST_SAVED = "تنظیمات صفحه اول با موفقیت ذخیره شد ✓"

    /** پیام `onSave` صفحهٔ تنظیمات (`Ce`) و خانه (`re`)؛ فوراً با [TOAST_SAVED] جایگزین می‌شوند (فقط سند). */
    const val WEBVIEW_TOAST_SETTINGS = "تنظیمات صفحه اول به‌روزرسانی شد."
    const val WEBVIEW_TOAST_HOME = "تنظیمات ویجت‌های صفحه اول با موفقیت ذخیره شد"

    // منوی «…» ویجت خانه (`fc`) و `ce`.
    const val MENU_TITLE = "گزینه‌های ویجت"
    const val MENU_MANAGE = "مدیریت"
    const val MENU_REMOVE = "حذف"
    const val TOAST_REMOVED = "ویجت با موفقیت از صفحه اصلی حذف شد"

    // دکمهٔ تم سربرگ خانه (`N` ریشه).
    const val TOAST_THEME_LIGHT = "تم روشن فعال شد ☀️"
    const val TOAST_THEME_DARK = "تم تیره فعال شد 🌙"
}
