package com.maymoney.app.perf

import kotlinx.coroutines.MainCoroutineDispatcher
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.CoroutineContext

/**
 * N25: «رشتهٔ اصلی» ساختگی برای [ScreenOpenBenchmarkTest] — یک رشتهٔ تک‌کاره که زمان هر کار را می‌شمارد (کل و بلندترین تکهٔ
 * پیوسته). `immediate` مثل `Dispatchers.Main.immediate` اندروید روی همان رشته بی صف اجرا می‌کند.
 */
class FakeMainDispatcher : MainCoroutineDispatcher() {
    @Volatile private var thread: Thread? = null
    private val pool = Executors.newSingleThreadExecutor { r -> Thread(r, "fake-main").also { thread = it } }
    private val pending = AtomicInteger()
    @Volatile private var busyNs = 0L
    @Volatile private var longestNs = 0L
    @Volatile private var depth = 0

    private fun timed(block: () -> Unit) {
        if (depth > 0) { block(); return }
        depth++
        val t0 = System.nanoTime()
        try { block() } finally {
            val d = System.nanoTime() - t0
            busyNs += d
            if (d > longestNs) longestNs = d
            depth--
        }
    }

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        pending.incrementAndGet()
        pool.execute { try { timed { block.run() } } finally { pending.decrementAndGet() } }
    }

    override val immediate: MainCoroutineDispatcher = object : MainCoroutineDispatcher() {
        override val immediate: MainCoroutineDispatcher get() = this
        override fun isDispatchNeeded(context: CoroutineContext): Boolean = Thread.currentThread() !== thread
        override fun dispatch(context: CoroutineContext, block: Runnable) = this@FakeMainDispatcher.dispatch(context, block)
    }

    /** [block] روی رشتهٔ اصلی (زمانش شمرده می‌شود). */
    fun <T> run(block: () -> T): T {
        pending.incrementAndGet()
        return try {
            pool.submit(Callable { var v: T? = null; timed { v = block() }; @Suppress("UNCHECKED_CAST") (v as T) }).get()
        } finally { pending.decrementAndGet() }
    }

    fun idle(): Boolean = pending.get() == 0

    fun resetStats() { busyNs = 0; longestNs = 0 }

    fun busyMs(): Double = busyNs / 1e6

    fun longestMs(): Double = longestNs / 1e6

    fun close() { pool.shutdownNow() }
}
