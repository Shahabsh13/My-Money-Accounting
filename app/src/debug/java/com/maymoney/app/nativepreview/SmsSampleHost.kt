package com.maymoney.app.nativepreview

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.maymoney.app.ui.feature.permissions.SmsSampleScreen
import com.maymoney.app.ui.feature.permissions.SmsSampleViewModel

/**
 * B179: صفحهٔ «آموزش پیامک بانک» (از اعلان کم‌صدای پیامک نامفهوم یا راهنمای HyperOS «مدیریت دسترسی‌ها»)؛ Back و «‹» به [onClose]؛
 * پس از ذخیره/کنار گذاشتن پیام کوتاه ([onDone]: متن، تعداد پیامک افزوده به پیام‌بانک) و بستن.
 */
@Composable
internal fun SmsSampleHost(vm: SmsSampleViewModel, onClose: () -> Unit, onDone: (String, Int) -> Unit) {
    val state by vm.state.collectAsState()
    BackHandler { onClose() }
    LaunchedEffect(state.done) {
        val done = state.done ?: return@LaunchedEffect
        vm.consumeDone()
        onDone(done, state.added)
    }
    SmsSampleScreen(
        state = state,
        onBack = onClose,
        onAmount = vm::selectAmount,
        onType = vm::selectType,
        onBank = vm::selectBank,
        onSender = vm::setSender,
        onSave = vm::save,
        onDismissSample = vm::dismissSample,
    )
}

/**
 * B179: لایهٔ تمام‌صفحهٔ «آموزش پیامک بانک» بیرون از زنجیرهٔ صفحه‌های `setContent` (سقف ۶۴KB متد): فقط وقتی باز است رسم می‌شود و Back
 * آن مقدم است؛ بستن صفحهٔ زیرین (خانه یا «مدیریت دسترسی‌ها») را نشان می‌دهد. پس از ذخیره پیام کوتاه و تازه شدن پیام‌بانک/خانه.
 */
@Composable
internal fun SmsSampleRoute(
    vm: SmsSampleViewModel,
    payambank: com.maymoney.app.ui.feature.payambank.PayambankViewModel,
    home: com.maymoney.app.ui.feature.home.HomeViewModel,
    onToast: (com.maymoney.app.ui.feature.transactions.TransactionToastUi) -> Unit,
) {
    val visible by vm.visible.collectAsState()
    if (!visible) return
    SmsSampleHost(vm, onClose = vm::close) { text, added ->
        onToast(
            com.maymoney.app.ui.feature.transactions.TransactionToastUi(
                com.maymoney.app.ui.feature.transactions.TransactionToastUi.nextId(),
                com.maymoney.app.ui.feature.transactions.TransactionToastUi.clean(text),
            ),
        )
        if (added > 0) {
            payambank.deviceResult(com.maymoney.app.domain.model.SmsFetch(null, added = added))
            home.refresh()
            home.reloadNotifications()
        }
        vm.close()
    }
}
