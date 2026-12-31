package com.maymoney.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * B198 (N23): فقط **یک** صفحه‌کلید در هر لحظه — مثل `214-hesabno-numeric-keyboard.js` WebView:
 * - باز شدن صفحه‌کلید مبلغ برنامه ([KeypadImeGuard] با `open = true`) فوکوس هر فیلد متنی را برمی‌دارد و صفحه‌کلید سیستم را می‌بندد
 *   (`dismissNativeKeyboard`: blur همهٔ input/textarea + `virtualKeyboard.hide`)؛
 * - فوکوس گرفتن یک فیلد متنی تازه وقتی صفحه‌کلید مبلغ باز است ([closeKeypadOnTextFocus]) اول صفحه‌کلید مبلغ را می‌بندد و پیش‌نویسش را
 *   دور می‌ریزد، ولی فوکوس و صفحه‌کلید سیستم می‌مانند (`handleFocusIn` ⇒ `hideKeyboard(false, true)`).
 *
 * فیلد مبلغ خودش هیچ‌گاه TextField قابل‌ویرایش نیست (فقط لمس ⇒ صفحه‌کلید برنامه)، پس صفحه‌کلید سیستم از خود آن باز نمی‌شود.
 */
@Composable
fun KeypadImeGuard(open: Boolean) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(open) {
        if (open) {
            focus.clearFocus(force = true)
            keyboard?.hide()
        }
    }
}

/**
 * روی ظرف فیلدهای متنی صفحه: گذر «بی فوکوس ⇒ فوکوس» هر فرزند وقتی صفحه‌کلید مبلغ باز است [onClose] را صدا می‌زند.
 * فقط گذر شمرده می‌شود (نه وضعیت)، تا فوکوسی که پیش از باز شدن صفحه‌کلید بود و [KeypadImeGuard] برش می‌دارد آن را نبندد.
 */
fun Modifier.closeKeypadOnTextFocus(open: Boolean, onClose: () -> Unit): Modifier = composed {
    val isOpen by rememberUpdatedState(open)
    val close by rememberUpdatedState(onClose)
    val last = remember { booleanArrayOf(false) }
    onFocusChanged { s ->
        val now = s.hasFocus
        if (now && !last[0] && isOpen) close()
        last[0] = now
    }
}
