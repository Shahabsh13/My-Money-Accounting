package com.maymoney.app.nativepreview

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.maymoney.app.domain.model.SmsFetch
import com.maymoney.app.domain.model.SmsNotice
import com.maymoney.app.ui.feature.home.HomeViewModel
import com.maymoney.app.ui.feature.payambank.PayambankViewModel
import kotlinx.coroutines.flow.SharedFlow

/**
 * گام ۷ (پیامک گوشی، ۲۰۲۶-۱۲-۳۰): اثرهای سراسری «پیامبانک» بیرون از `setContent` (سقف اندازهٔ متد):
 * - پنجرهٔ مجوز اندروید «دریافت از گوشی» (READ_SMS + RECEIVE_SMS در یک پنجره، B172؛ کد ۱۰۰۳ `MainActivity`) و پاسخ آن؛
 * - نتیجه‌های بیرون از صفحه ([results]: پس از دادن مجوز در «مدیریت دسترسی‌ها»/اجرای اول، پیامک رسیدهٔ زنده در نسخهٔ نصبی): صفحهٔ
 *   پیامبانک دوباره خوانده و کارت پیامبانک خانه تازه می‌شود (رویداد `hesabno:payambank:updated`)؛
 * - اعلان‌های سیستمی پیامک‌های تازه ([post]؛ پیش‌نمایش debug هیچ اعلان سیستمی نمی‌فرستد، ردیف «مرکز اعلان‌ها» در هر حال ثبت است).
 */
@Composable
internal fun DeviceSmsEffects(
    payambank: PayambankViewModel,
    home: HomeViewModel,
    results: SharedFlow<SmsFetch>,
    post: (List<SmsNotice>) -> Unit,
) {
    val state by payambank.state.collectAsState()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { payambank.smsPermissionResult() }
    LaunchedEffect(state.smsPermissionRequest) {
        if (state.smsPermissionRequest != null) launcher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS))
    }
    LaunchedEffect(state.smsNotices) {
        if (state.smsNotices.isNotEmpty()) {
            post(state.smsNotices)
            payambank.consumeSmsNotices()
            home.reloadNotifications()
        }
    }
    LaunchedEffect(Unit) {
        results.collect { r ->
            payambank.deviceResult(r)
            if (r.added > 0) home.refresh()
        }
    }
}
