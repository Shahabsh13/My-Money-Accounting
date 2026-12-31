package com.maymoney.app.nativepreview

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.maymoney.app.ui.feature.payambank.PayambankViewModel
import com.maymoney.app.ui.feature.payambank.SmsAccountSheet
import com.maymoney.app.ui.motion.MotionSheetHost

/**
 * N29/B215: برگهٔ «کدوم حساب؟» بالای صفحهٔ فعلی (بیرون از زنجیرهٔ صفحه‌ها تا لمس اعلان پیامک از خانه هم آن را نشان دهد). Back برگه را
 * می‌بندد؛ انتخاب برای «ثبت تراکنش»/اعلان، فرم «ثبت دریافت/پرداخت» را با همان حساب باز می‌کند.
 */
@Composable
internal fun SmsAccountSheetRoute(vm: PayambankViewModel) {
    val state by vm.state.collectAsState()
    if (state.accountSheet != null) BackHandler { vm.dismissSheet() }
    MotionSheetHost(state.accountSheet) { ui ->
        SmsAccountSheet(
            ui = ui,
            themeRaw = state.themeRaw,
            onChoose = vm::chooseSheetAccount,
            onLearn = vm::setSheetLearn,
            onIgnoreSuffix = vm::ignoreSheetSuffix,
            onIgnoreBank = vm::ignoreSheetBank,
            onDismiss = vm::dismissSheet,
        )
    }
}
