package com.maymoney.app.nativepreview

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.maymoney.app.data.repository.DevicePermissionRepositoryImpl
import com.maymoney.app.ui.feature.permissions.PermissionsScreen
import com.maymoney.app.ui.feature.permissions.PermissionsViewModel
import com.maymoney.app.ui.feature.profile.ProfileScreen
import com.maymoney.app.ui.feature.profile.ProfileViewModel
import com.maymoney.app.ui.feature.settings.SettingsViewModel
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import com.maymoney.app.ui.state.DeviceRequestUi

/**
 * فاز C (C-8c): اثرهای سراسری «مدیریت دسترسی‌ها»، «ذخیره اعلان‌ها» و «ذخیره و تأیید» پروفایل، بیرون از `setContent` (سقف اندازهٔ
 * متد): پیام‌های کوتاه سراسری ([onToast])، پنجرهٔ مجوز اندروید هر صفحه و پس از ذخیرهٔ پروفایل پیام و بستن صفحه ([onProfileSaved]).
 */
@Composable
internal fun PermissionsProfileEffects(
    permissions: PermissionsViewModel,
    settings: SettingsViewModel,
    profile: ProfileViewModel,
    onToast: (TransactionToastUi) -> Unit,
    onProfileSaved: () -> Unit,
) {
    val permissionsState by permissions.state.collectAsState()
    val settingsState by settings.state.collectAsState()
    val profileState by profile.state.collectAsState()
    LaunchedEffect(permissionsState.toast?.id) {
        permissionsState.toast?.let { onToast(it); permissions.consumeToast() }
    }
    LaunchedEffect(profileState.saved?.id) {
        val saved = profileState.saved ?: return@LaunchedEffect
        onToast(TransactionToastUi(TransactionToastUi.nextId(), TransactionToastUi.clean(saved.toast)))
        profile.consumeSaved()
        onProfileSaved()
    }
    DeviceRequestEffect(permissionsState.deviceRequest, permissions::deviceRequestDone)
    DeviceRequestEffect(settingsState.deviceRequest, settings::deviceRequestDone)
}

/**
 * بند ۵: «مدیریت دسترسی‌ها» (`oq`) روی «بیشتر»؛ برگشت، «تأیید و ذخیره» (در WebView فقط بستن) و Back سیستم به [onClose]. فاز C (C-8c):
 * کلیدها، «بازنشانی پیش‌فرض» و «اعطای همه» در stored_values؛ پنجرهٔ مجوز اندروید در [PermissionsProfileEffects].
 */
@Composable
internal fun PermissionsHost(vm: PermissionsViewModel, onClose: () -> Unit, smsSample: com.maymoney.app.ui.feature.permissions.SmsSampleViewModel? = null) {
    val state by vm.state.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    BackHandler { onClose() }
    PermissionsScreen(
        state = state,
        onBack = onClose,
        onToggleDetails = vm::toggleDetails,
        onToggle = vm::toggle,
        onAction = vm::onAction,
        // B210 (UI-M8): راهنما روی همهٔ گوشی‌ها؛ زبانهٔ آغازین «سامسونگ» یا «شیائومی / پوکو» از سازنده. «تنظیمات برنامه» صفحهٔ جزئیات برنامه.
        // «شمارهٔ فرستندهٔ بانک» از این کارت به «پیام بانک» رفت (A6).
        smsGuideBrand = com.maymoney.app.ui.feature.permissions.SmsGuideText.initialBrand(android.os.Build.MANUFACTURER, android.os.Build.BRAND),
        onSmsAppSettings = { openAppDetails(context) },
        onToggleSmsLog = vm::toggleSmsLog,
    )
}

/** B180: صفحهٔ «اطلاعات برنامه» اندروید (Autostart و مجوزهای HyperOS از همان‌جا). */
private fun openAppDetails(context: android.content.Context) {
    runCatching {
        context.startActivity(
            android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/**
 * بند ۸-۲: «ویرایش پروفایل» بی نوار پایین (مثل WebView)؛ «‹» و Back سیستم (073) بی پرسش به صفحهٔ مبدأ ([onClose]) و ویرایش‌های
 * ذخیره‌نشده کنار گذاشته می‌شوند. فاز C (C-8c): «ذخیره و تأیید» معتبر می‌نویسد؛ پیام و بستن در [PermissionsProfileEffects].
 */
@Composable
internal fun ProfileHost(vm: ProfileViewModel, onClose: () -> Unit) {
    val state by vm.state.collectAsState()
    BackHandler { onClose() }
    // N12/B189: Back اول انتخابگر شکلک/رنگ باز را می‌بندد و روی «ویرایش پروفایل» می‌ماند.
    if (state.pickerOpen) BackHandler { vm.togglePicker() }
    ProfileScreen(
        state = state,
        onBack = onClose,
        onTogglePicker = vm::togglePicker,
        onEmoji = vm::selectEmoji,
        onColor = vm::selectColor,
        onFirstName = vm::setFirstName,
        onLastName = vm::setLastName,
        onMobile = vm::setMobile,
        onEmail = vm::setEmail,
        onCopy = vm::copyCode,
        onSave = { vm.save() },
        onDismissToast = vm::dismissToast,
    )
}

/**
 * یک درخواست مجوز: همهٔ مجوزهای manifest کلیدها در **یک** `RequestMultiplePermissions` (B126)، سپس در صورت نیاز صفحهٔ اعلان‌های
 * برنامه در تنظیمات اندروید (`ACTION_APP_NOTIFICATION_SETTINGS`، همان `requestNotificationPermission` در `MainActivity`). [onDone]
 * پس از پاسخ پنجره (یا بی‌درنگ وقتی پنجره‌ای لازم نیست) صدا زده می‌شود. مشترک میان «مدیریت دسترسی‌ها»، «ذخیره اعلان‌ها» و گام
 * «دسترسی‌های برنامه» اجرای اول ([OnboardingHost]) تا هر سه یک مسیر درخواست داشته باشند.
 */
@Composable
internal fun DeviceRequestEffect(request: DeviceRequestUi?, onDone: () -> Unit) {
    val context = LocalContext.current
    val pending = remember { mutableStateOf<DeviceRequestUi?>(null) }
    val openSettings = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val done = pending.value
        pending.value = null
        onDone()
        if (done?.request?.openSettings == true) openSettings()
    }
    LaunchedEffect(request?.id) {
        val r = request ?: return@LaunchedEffect
        val manifest = r.request.keys.flatMap { DevicePermissionRepositoryImpl.manifestPermissions(it) }.distinct()
        if (manifest.isEmpty()) {
            onDone()
            if (r.request.openSettings) openSettings()
        } else {
            pending.value = r
            launcher.launch(manifest.toTypedArray())
        }
    }
}
