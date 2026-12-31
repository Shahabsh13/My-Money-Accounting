package com.maymoney.app.domain.usecase.cloud

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * N20: هر [trigger] زمان‌سنج [delayMs] را از نو شروع می‌کند؛ [action] فقط یک بار پس از آخرین فراخوانی اجرا می‌شود (بارگذاری خودکار چند
 * ثانیه پس از آخرین تغییر داده).
 */
class Debouncer(private val scope: CoroutineScope, private val delayMs: Long, private val action: suspend () -> Unit) {
    private var job: Job? = null

    @Synchronized
    fun trigger() {
        job?.cancel()
        job = scope.launch {
            delay(delayMs)
            action()
        }
    }

    @Synchronized
    fun cancel() {
        job?.cancel()
        job = null
    }
}
