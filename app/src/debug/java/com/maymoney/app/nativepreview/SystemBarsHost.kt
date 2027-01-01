package com.maymoney.app.nativepreview

import android.app.Activity
import androidx.compose.runtime.Composable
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
 * - صفحه‌های دیگر: بالا رنگ سربرگ، پایین زمینهٔ پوستهٔ صفحه؛ اگر صفحه زمینهٔ پایین خودش را دارد ([bottom]، مثلاً گزارش‌های
 *   تمام‌صفحهٔ بی نوار زبانه — ترازنامهٔ آزمایشی، مانده‌ها، اعضا و پروژه‌ها؛ B193) همان رنگ.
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
        /** B193 (UI-M4): رنگ پایین صفحهٔ بی نوار زبانه که زمینهٔ پایینش با پوسته فرق دارد؛ null ⇒ پوسته. */
        bottom: androidx.compose.ui.graphics.Color? = null,
    ): SystemBarStyle {
        if (splash) return SystemBarStyle.Default
        if (lock) LaunchLockPalette.forTheme(lockLight).let { return SystemBarStyle(it.PageTop, it.PageBottom) }
        if (onboarding) {
            val p = OnboardingPalette.forTheme(onboardingLight)
            return if (onboardingIntro) SystemBarStyle(p.IntroPage, p.IntroPage) else SystemBarStyle(p.PageFrom, p.PageTo)
        }
        val home = HomePalette.forTheme(themeRaw)
        return SystemBarStyle(top = home.HeaderBackground, bottom = if (tabBar) home.NavSurface else bottom ?: home.ShellBackground)
    }
}

/**
 * B193 (N16، UI-M4، تأیید مالک ۲۰۲۶-۱۲-۳۱): گزارش‌های پیشرفتهٔ تمام‌صفحه که نوار زبانه ندارند (`TrialBalanceScreen`، `BalancesScreen`،
 * `FamilyProjectScreen`) و رنگ پایین هر کدام (زمینهٔ صفحه یا نوار بازهٔ پایین آن) برای نوار پایین سیستم (D1).
 */
internal object FullPageReports {
    val ids: Set<String> = setOf("trialBalance", "balances", "family")

    fun bottom(report: String, theme: String?): androidx.compose.ui.graphics.Color = when (report) {
        "balances" -> com.maymoney.app.ui.feature.reports.LedgerReportsPalette.forTheme(theme).BottomBar
        "family" -> com.maymoney.app.ui.feature.reports.FamilyProjectScreenColors.bottom(theme)
        else -> com.maymoney.app.ui.feature.reports.TrialBalanceScreenColors.page(theme)
    }
}

/** D1: رنگ‌های [style] را روی ریشهٔ Activity (نوار بالا و زمینهٔ پایین، B160) و آیکون‌های نوار سیستم می‌گذارد. */
/**
 * B230: با `SideEffect` (پس از اعمال همان بازترکیب، پیش از رسم همان قاب) به‌جای `LaunchedEffect` که یک قاب یا بیشتر دیرتر اجرا
 * می‌شد و نوار پرده پس از رفتن آن روی صفحه می‌ماند؛ فقط وقتی سبک عوض شد.
 */
@Composable
internal fun SystemBarsHost(activity: Activity, style: SystemBarStyle) {
    val applied = androidx.compose.runtime.remember { arrayOfNulls<SystemBarStyle>(1) }
    androidx.compose.runtime.SideEffect {
        if (applied[0] != style) {
            SystemBarInsets.applyStyle(activity.findViewById(android.R.id.content), activity.window, style)
            applied[0] = style
        }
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
    /** B193: رنگ پایین صفحهٔ بی نوار زبانه در تم فعلی (null ⇒ پوسته). */
    bottom: (String?) -> androidx.compose.ui.graphics.Color? = { null },
    /** B230: کدری کنونی پردهٔ آغاز (۱…۰ در محو)؛ نوارها آمیختهٔ رنگ پرده و صفحهٔ زیر آن‌اند. */
    splashAlpha: () -> Float = { 1f },
) {
    val h by home.state.collectAsState()
    val o by onboarding.state.collectAsState()
    val l by lock.state.collectAsState()
    val page = SystemBarChoice.styleFor(
        themeRaw = h.themeRaw,
        tabBar = tabBar,
        splash = false,
        lock = l.visible,
        lockLight = l.isLight,
        onboarding = o.visible,
        onboardingIntro = o.step == OnboardingStep.INTRO,
        onboardingLight = o.isLight,
        bottom = bottom(h.themeRaw),
    )
    // B230 (تست گوشی مالک ۲۰۲۷-۰۱-۰۱): نوارها دنبال پردهٔ آغاز؛ در محو ۲۴۰ms هم‌گام با آن به رنگ صفحهٔ زیرین می‌روند و پس از رفتن پرده
    // همان رنگ صفحه‌اند (پیش‌تر تا پایان محو سبز می‌ماندند و سپس با یک قاب تأخیر می‌پریدند).
    val style = if (splash) SystemBarStyle.blend(page, SystemBarChoice.styleFor(themeRaw = h.themeRaw, tabBar = tabBar, splash = true), splashAlpha()) else page
    SystemBarsHost(activity, style)
}
