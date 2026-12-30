package com.maymoney.app.nativepreview

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.maymoney.app.ui.feature.home.HomeViewModel
import com.maymoney.app.ui.feature.lock.LaunchLockViewModel
import com.maymoney.app.ui.feature.onboarding.OnboardingStep
import com.maymoney.app.ui.feature.onboarding.OnboardingViewModel
import com.maymoney.app.ui.components.SystemBarStyle
import com.maymoney.app.ui.feature.home.HomePalette
import com.maymoney.app.ui.feature.lock.LaunchLockPalette
import com.maymoney.app.ui.feature.onboarding.OnboardingPalette

/**
 * D1 (نمونهٔ طراحی ۲، UI-M2؛ تأیید مالک ۲۰۲۶-۱۲-۳۰ ۲۲:۴۰): کدام رنگ پشت نوارهای سیستم است، به ترتیب لایه‌ها از رو به زیر.
 * - پردهٔ آغاز (B184): همان #0C1F1D پرده.
 * - قفل شروع: زمینهٔ صفحهٔ قفل در تم فعلی.
 * - اجرای اول: تور ⇒ زمینهٔ تور؛ فرم شروع کار ⇒ دو سر گرادیان صفحه.
 * - صفحه‌های دارای نوار زبانه (خانه، تراکنش‌ها، گزارش‌ها، بیشتر): بالا رنگ سربرگ، پایین رنگ نوار زبانه‌ها (نوار زیر ناوبری ادامه دارد).
 * - صفحه‌های دیگر: بالا رنگ سربرگ، پایین زمینهٔ پوستهٔ صفحه.
 * تم تیره ⇒ نوارهای تیره با آیکون روشن؛ روشن ⇒ نوارهای روشن با آیکون تیره ([SystemBarStyle]).
 */
internal object SystemBarChoice {
    fun styleFor(
        themeRaw: String?,
        tabBar: Boolean,
        splash: Boolean = false,
        lock: Boolean = false,
        lockLight: Boolean = false,
        onboarding: Boolean = false,
        onboardingIntro: Boolean = false,
        onboardingLight: Boolean = false,
    ): SystemBarStyle {
        if (splash) return SystemBarStyle.Default
        if (lock) LaunchLockPalette.forTheme(lockLight).Page.let { return SystemBarStyle(it, it) }
        if (onboarding) {
            val p = OnboardingPalette.forTheme(onboardingLight)
            return if (onboardingIntro) SystemBarStyle(p.IntroPage, p.IntroPage) else SystemBarStyle(p.PageFrom, p.PageTo)
        }
        val home = HomePalette.forTheme(themeRaw)
        return SystemBarStyle(top = home.HeaderBackground, bottom = if (tabBar) home.NavSurface else home.ShellBackground)
    }
}

/** D1: رنگ‌های [style] را روی ریشهٔ Activity (نوار بالا و زمینهٔ پایین، B160) و آیکون‌های نوار سیستم می‌گذارد. */
@Composable
internal fun SystemBarsHost(activity: Activity, style: SystemBarStyle) {
    LaunchedEffect(style) {
        SystemBarInsets.applyStyle(activity.findViewById(android.R.id.content), activity.window, style)
    }
}

/** D1: میزبان رنگ نوارها از وضعیت خانه (تم)، اجرای اول، قفل شروع و پردهٔ آغاز (بیرون از `setContent` به‌خاطر سقف اندازهٔ متد). */
@Composable
internal fun SystemBarsRoute(
    activity: Activity,
    home: HomeViewModel,
    onboarding: OnboardingViewModel,
    lock: LaunchLockViewModel,
    tabBar: Boolean,
    splash: Boolean,
) {
    val h by home.state.collectAsState()
    val o by onboarding.state.collectAsState()
    val l by lock.state.collectAsState()
    val style = SystemBarChoice.styleFor(
        themeRaw = h.themeRaw,
        tabBar = tabBar,
        splash = splash,
        lock = l.visible,
        lockLight = l.isLight,
        onboarding = o.visible,
        onboardingIntro = o.step == OnboardingStep.INTRO,
        onboardingLight = o.isLight,
    )
    SystemBarsHost(activity, style)
}
