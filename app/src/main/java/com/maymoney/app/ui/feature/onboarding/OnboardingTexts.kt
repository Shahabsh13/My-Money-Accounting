package com.maymoney.app.ui.feature.onboarding

import com.maymoney.app.domain.model.OnboardingSlide

/**
 * متن‌های ثابت تور معرفی و فرم شروع کار (217 WebView؛ ساخته از قواعد دامنه در [OnboardingViewModel.TEXTS] تا Composableها به
 * use case وابسته نشوند). [dayOptions]: (شناسه، رقم فارسی) گزینه‌های «زمان یادآوری چک وام و قسط»؛ برچسب «N روز قبل».
 */
data class OnboardingTexts(
    val brand: String,
    val next: String,
    val skip: String,
    val slides: List<OnboardingSlide>,
    val kickers: List<String>,
    val restoreTitle: String,
    val restoreDrive: String,
    val restoreFile: String,
    val nextPlain: String,
    val previous: String,
    val profileTitle: String,
    val firstLabel: String,
    val lastLabel: String,
    val mobileLabel: String,
    val firstPlaceholder: String,
    val lastPlaceholder: String,
    val mobilePlaceholder: String,
    val permissionsTitle: String,
    val permissionsSub: String,
    val preferencesTitle: String,
    val dailyLabel: String,
    val daysLabel: String,
    val dayOptions: List<Pair<String, String>>,
    val dayWord: String,
    val finish: String,
    val backToPermissions: String,
    // N20: ورود با گوگل.
    val cloudSignIn: String = "",
    val cloudSkip: String = "",
    val cloudReplace: String = "",
    val cloudMerge: String = "",
    val cloudLater: String = "",
    val cloudBusy: String = "",
)
