package com.maymoney.app.domain.usecase.home

/**
 * `Array.prototype.sort` موتور V8 برای آرایه‌های کوچک: «run» اولیه (برعکس کردن run نزولی اکید) و سپس
 * درج دودویی؛ همان ترتیبی که WebView با مقایسه‌گر غیرتراگذر (مثل `Qr`) می‌سازد.
 *
 * V8 برای کمتر از ۶۴ قلم دقیقاً همین را اجرا می‌کند؛ برای فهرست‌های بلندتر V8 ادغام هم انجام می‌دهد و این
 * پیاده‌سازی همان درج دودویی را ادامه می‌دهد (برای مقایسه‌گر تراگذر نتیجه یکسان است).
 */
object JsArraySort {
    /** فهرست مرتب‌شده با [compare] (مقدار منفی یعنی a قبل از b). */
    fun <T> sorted(items: List<T>, compare: (T, T) -> Double): List<T> {
        val a = items.toMutableList()
        val n = a.size
        if (n < 2) return a
        var runLength = 2
        val descending = compare(a[1], a[0]) < 0
        var previous = a[1]
        for (index in 2 until n) {
            val current = a[index]
            val order = compare(current, previous)
            if (descending) { if (order >= 0) break } else if (order < 0) break
            previous = current
            runLength++
        }
        if (descending) a.subList(0, runLength).reverse()
        for (start in runLength until n) {
            val pivot = a[start]
            var left = 0
            var right = start
            while (left < right) {
                val mid = left + ((right - left) shr 1)
                if (compare(pivot, a[mid]) < 0) right = mid else left = mid + 1
            }
            for (k in start downTo left + 1) a[k] = a[k - 1]
            a[left] = pivot
        }
        return a
    }
}
