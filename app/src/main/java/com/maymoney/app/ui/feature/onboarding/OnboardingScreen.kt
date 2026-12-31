package com.maymoney.app.ui.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * لایهٔ تمام‌صفحهٔ اجرای اول (217): تور معرفی (`#hesabno-intro-tour`) یا فرم شروع کار (`#hesabno-first-run`). فقط وقتی
 * [OnboardingUiState.visible] است کشیده می‌شود؛ میزبان آن را روی همهٔ صفحه‌ها می‌گذارد (مثل overlay ثابت WebView).
 */
@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onNextSlide: () -> Unit,
    onSkipIntro: () -> Unit,
    actions: OnboardingWizardActions,
) {
    if (!state.visible) return
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: قفل و اجرای اول رنگ و متن خودشان را نگه می‌دارند (بی سبک مبلغ مشترک).
        com.maymoney.app.ui.feature.home.LocalAmountStyling provides false,
    ) {
        if (state.step == OnboardingStep.INTRO) {
            val t = state.texts
            IntroTourScreen(
                slides = t.slides,
                index = state.slide.coerceIn(0, t.slides.size - 1),
                kicker = t.kickers[state.slide.coerceIn(0, t.kickers.size - 1)],
                brand = t.brand,
                nextLabel = t.next,
                skipLabel = t.skip,
                p = OnboardingPalette.forTheme(state.isLight),
                onNext = onNextSlide,
                onSkip = onSkipIntro,
            )
        } else {
            OnboardingWizardScreen(state, actions)
        }
    }
}
