package com.maymoney.app.ui.feature.onboarding

import com.maymoney.app.ui.state.DeviceRequestUi

/**
 * وضعیت اجرای اول (217 WebView). [visible] فقط وقتی تور یا فرم روی صفحه است؛ [finishedSeq] پس از «ورود به برنامه» یک واحد بالا
 * می‌رود تا میزبان صفحه‌ها را تازه کند. خطاها همان متن `err.textContent`اند و [firstInvalid]… حلقهٔ `data-hesabno-invalid`.
 * [timeLabel] نمایش ورودی ساعت مثل مرجع («09:00 PM»).
 */
data class OnboardingUiState(
    val visible: Boolean = false,
    val step: OnboardingStep = OnboardingStep.INTRO,
    val slide: Int = 0,
    val isLight: Boolean = false,
    val first: String = "",
    val last: String = "",
    val mobile: String = "",
    val firstError: String = "",
    val lastError: String = "",
    val mobileError: String = "",
    val firstInvalid: Boolean = false,
    val lastInvalid: Boolean = false,
    val mobileInvalid: Boolean = false,
    val restoreStatus: String = "",
    /** انتخابگری که میزبان باز می‌کند (بازیابی اجرای اول). */
    val restoreRequest: OnboardingRestoreRequest? = null,
    /** `restoredFromBackup`: بازیابی موفق شد (دکمهٔ «بعدی» بی پیکان). */
    val restored: Boolean = false,
    /**
     * N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱): [cloudSignIn] دکمهٔ گوگل گام بازیابی «ورود با گوگل» است (نسخهٔ نصبی)؛ [cloudBusy] در حال ورود/دریافت؛
     * [cloudOffer] متن پیشنهاد بازیابی وقتی حساب پشتیبان ابری دارد (null = نه)؛ [cloudPassphrase] پرسش گذرواژهٔ پشتیبان رمزدار (null = نه،
     * true = گذرواژهٔ قبلی نادرست بود).
     */
    val cloudSignIn: Boolean = false,
    val cloudBusy: Boolean = false,
    val cloudOffer: String? = null,
    val cloudPassphrase: Boolean? = null,
    val permissions: List<OnboardingPermissionUi> = emptyList(),
    val dailyReminder: Boolean = true,
    val time: String = "21:00",
    val timeLabel: String = "09:00 PM",
    val checkAlertDays: String = "3",
    val deviceRequest: DeviceRequestUi? = null,
    val finishedSeq: Long = 0,
    /** B183: تصمیم شروع ([OnboardingViewModel.launch]: تور/فرم شروع یا هیچ) گرفته شد؛ پردهٔ آغاز تا آن وقت می‌ماند. */
    val startResolved: Boolean = false,
    val texts: OnboardingTexts = OnboardingViewModel.TEXTS,
)

/** انتخابگر بازیابی اجرای اول: درایو (`HnBridge.readFromCloudDrive`/`pickCloudBackupToRestore`) یا فایل دستگاه. */
enum class OnboardingRestoreRequest { DRIVE, FILE }
