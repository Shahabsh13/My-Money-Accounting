package com.maymoney.app.nativepreview

import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.maymoney.app.ui.feature.lock.LaunchLockScreen
import com.maymoney.app.ui.feature.lock.LaunchLockTexts
import com.maymoney.app.ui.feature.lock.LaunchLockViewModel

/**
 * قفل شروع (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸؛ 067 WebView) روی همه‌چیز، حتی اجرای اول، بیرون از بدنهٔ `setContent`. «بازگشایی با
 * اثر انگشت» همان پنجرهٔ `HnBridge.authenticateBiometric` در `MainActivity` را باز می‌کند (BiometricPrompt سیستمی، اندروید ۹+؛
 * پایین‌تر ⇒ ناموفق): فقط `onAuthenticationSucceeded` باز می‌کند؛ ناموفق/خطا/«استفاده از رمز ۴ رقمی» ⇒ خطا. Back سیستم با قفل
 * باز برنامه را می‌بندد ([onExit]) و هرگز قفل را رد نمی‌کند.
 */
@Composable
internal fun LaunchLockHost(vm: LaunchLockViewModel, onExit: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(state.biometricRequest) {
        if (state.biometricRequest > 0 && state.visible) authenticate(context, state.texts, vm::biometricResult)
    }
    if (!state.visible) return
    BackHandler { onExit() }
    LaunchLockScreen(state = state, onKey = vm::press, onBiometric = vm::requestBiometric)
}

private fun authenticate(context: Context, t: LaunchLockTexts, onResult: (Boolean) -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        onResult(false)
        return
    }
    authenticateP(context, t, onResult)
}

@RequiresApi(Build.VERSION_CODES.P)
private fun authenticateP(context: Context, t: LaunchLockTexts, onResult: (Boolean) -> Unit) {
    runCatching {
        val executor = context.mainExecutor
        val prompt = BiometricPrompt.Builder(context)
            .setTitle(t.promptTitle)
            .setSubtitle(t.promptSubtitle)
            .setNegativeButton(t.promptNegative, executor) { _, _ -> onResult(false) }
            .build()
        prompt.authenticate(
            CancellationSignal(),
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = onResult(true)
                override fun onAuthenticationFailed() = onResult(false)
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) = onResult(false)
            },
        )
    }.onFailure { onResult(false) }
}
