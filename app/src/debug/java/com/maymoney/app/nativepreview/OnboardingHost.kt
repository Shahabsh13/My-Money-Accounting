package com.maymoney.app.nativepreview

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.maymoney.app.ui.feature.onboarding.OnboardingScreen
import com.maymoney.app.ui.feature.onboarding.OnboardingViewModel
import com.maymoney.app.ui.feature.onboarding.OnboardingWizardActions

/**
 * اجرای اول (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸؛ 217 WebView) روی همهٔ صفحه‌ها، بیرون از بدنهٔ `setContent` (سقف ۶۴KB متد).
 * پنجرهٔ مجوز اندروید گام دسترسی‌ها همان [DeviceRequestEffect] «مدیریت دسترسی‌ها» است؛ ورودی ساعت انتخابگر ساعت ۲۴ساعتهٔ
 * اندروید را باز می‌کند. Back سیستم گام قبلی است؛ در تور و گام بازیابی [onExit] (نسخهٔ نصبی: بستن برنامه، مثل خروج پیش از
 * پایان اجرای اول در WebView که دفعهٔ بعد از همان‌جا ادامه می‌دهد؛ پیش‌نمایش debug: بستن لایه). پس از «ورود به برنامه»
 * [onFinished] صفحه‌ها را دوباره می‌خواند (`__hesabnoSoftReload`).
 */
@Composable
internal fun OnboardingHost(vm: OnboardingViewModel, onExit: () -> Unit, onFinished: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(state.finishedSeq) { if (state.finishedSeq > 0) onFinished() }
    DeviceRequestEffect(state.deviceRequest, vm::deviceRequestDone)
    if (!state.visible) return
    BackHandler { if (!vm.back()) onExit() }
    OnboardingScreen(
        state = state,
        onNextSlide = vm::nextSlide,
        onSkipIntro = vm::skipIntro,
        actions = OnboardingWizardActions(
            onRestore = vm::restore,
            onGoProfile = vm::goProfile,
            onBackToRestore = vm::backToRestore,
            onFirst = vm::setFirst,
            onLast = vm::setLast,
            onMobile = vm::setMobile,
            onSubmitProfile = vm::submitProfile,
            onTogglePermission = vm::togglePermission,
            onBackToProfile = vm::backToProfile,
            onNextFromPermissions = vm::nextFromPermissions,
            onToggleDaily = vm::toggleDaily,
            onTimeClick = {
                val (h, m) = state.time.split(':').let { (it.getOrNull(0)?.toIntOrNull() ?: 21) to (it.getOrNull(1)?.toIntOrNull() ?: 0) }
                TimePickerDialog(context, { _, hour, minute ->
                    vm.setTime("${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}")
                }, h.coerceIn(0, 23), m.coerceIn(0, 59), true).show()
            },
            onSelectDays = vm::selectDays,
            onFinish = vm::finish,
            onBackToPermissions = vm::backToPermissions,
            // N20: پیشنهاد بازیابی پشتیبان ابری پس از «ورود با گوگل».
            onCloudReplace = { vm.cloudRestore(com.maymoney.app.domain.model.BackupRestoreMode.REPLACE) },
            onCloudMerge = { vm.cloudRestore(com.maymoney.app.domain.model.BackupRestoreMode.MERGE) },
            onCloudLater = vm::cloudDecline,
        ),
    )
}
