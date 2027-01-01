package com.maymoney.app.nativeapp

import android.content.Context
import com.maymoney.app.di.AppContainer
import com.maymoney.app.domain.usecase.cloud.CloudSyncRules
import com.maymoney.app.domain.usecase.cloud.Debouncer
import java.util.Collections
import java.util.WeakHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * N20: بارگذاری خودکار چند ثانیه پس از هر تغییر داده. هر تغییر Room ([AppContainer.observeUserData]) بی‌درنگ در صف دستگاه ثبت می‌شود
 * (`markChanged`، پس بسته شدن برنامه آن را گم نمی‌کند) و [CloudSyncRules.DEBOUNCE_MS] پس از آخرین تغییر یک کار [CloudSyncWorker] می‌رود.
 * بی حساب پیوندشده هیچ کاری نمی‌شود. باز شدن برنامه: صف ناتمام ⇒ کار.
 */
object CloudAutoSync {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val installed: MutableSet<AppContainer> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))
    @Volatile private var debouncer: Debouncer? = null

    private fun debouncer(context: Context): Debouncer =
        debouncer ?: synchronized(this) {
            debouncer ?: Debouncer(scope, CloudSyncRules.DEBOUNCE_MS) { CloudSyncWorker.enqueue(context.applicationContext) }.also { debouncer = it }
        }

    /** یک بار برای هر ظرف (Activity یا ظرف پس‌زمینهٔ گیرنده‌ها). */
    fun install(context: Context, container: AppContainer) {
        if (!installed.add(container)) return
        val app = context.applicationContext
        container.observeUserData {
            scope.launch {
                val queued = runCatching { container.cloudSync.markChanged() }.getOrDefault(false)
                if (queued) debouncer(app).trigger()
            }
        }
    }

    /**
     * B218: تغییری که در پس‌زمینه پیش از [install] رخ داد (مثلاً پیامک بانکی گیرنده، ثبت اعلان یادآور) ⇒ همان مسیر ناظر: در صف و
     * debounce. بی حساب پیوندشده `markChanged` هیچ نمی‌کند.
     */
    fun noteChange(context: Context, container: AppContainer) {
        val app = context.applicationContext
        scope.launch {
            val queued = runCatching { container.cloudSync.markChanged() }.getOrDefault(false)
            if (queued) debouncer(app).trigger()
        }
    }

    /** باز شدن/بازگشت به برنامه: تغییر در صف ⇒ تلاش (با شبکه). */
    fun onAppOpened(context: Context, container: AppContainer) {
        scope.launch { if (runCatching { container.cloudSync.hasPending() }.getOrDefault(false)) CloudSyncWorker.enqueue(context.applicationContext) }
    }
}
