package com.maymoney.app.nativepreview

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.maymoney.app.ui.feature.update.UpdateCard
import com.maymoney.app.ui.feature.update.UpdatePhase
import com.maymoney.app.ui.feature.update.UpdateViewModel

/** N30: کارت به‌روزرسانی روی هر صفحه؛ Back = «بعداً» (در دانلود = «لغو»). بررسی هنگام باز شدن یک بار در هر ساخت میزبان. */
@Composable
internal fun UpdateHost(vm: UpdateViewModel) {
    LaunchedEffect(Unit) { vm.onAppOpen() }
    val state by vm.state.collectAsState()
    if (!state.visible) return
    BackHandler { if (state.phase == UpdatePhase.DOWNLOADING) vm.cancel() else if (state.phase == UpdatePhase.IDLE) vm.later() }
    UpdateCard(state, onPrimary = vm::primary, onLater = vm::later, onCancel = vm::cancel)
}
