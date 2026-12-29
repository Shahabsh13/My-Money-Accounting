package com.maymoney.app.domain.model

/** آنچه یک بار باز شدن برنامه نشان می‌دهد (`startFirstRun` در 217): هیچ، تور معرفی (`showIntro`) یا مستقیم فرم شروع کار (`mount`). */
enum class OnboardingLaunch {
    NONE,
    INTRO,
    WIZARD,
}
