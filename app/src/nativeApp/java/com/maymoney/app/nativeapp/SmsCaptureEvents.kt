package com.maymoney.app.nativeapp

import com.maymoney.app.domain.model.SmsFetch
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** B175: نتیجهٔ گیرندهٔ پیامک برای Activity باز (پیام‌بانک و خانه دوباره خوانده شوند)؛ برنامهٔ بسته ⇒ کسی گوش نمی‌دهد و چیزی گم نمی‌شود (داده در پایگاه است). */
internal object SmsCaptureEvents {
    private val flow = MutableSharedFlow<SmsFetch>(extraBufferCapacity = 16)
    val results: SharedFlow<SmsFetch> get() = flow

    fun emit(result: SmsFetch) {
        flow.tryEmit(result)
    }
}
