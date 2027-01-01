package com.maymoney.app.ui.components

/**
 * B238 (۲۰۲۷-۰۱-۰۲): بزرگ‌ترین اندازهٔ قلم از [maxSp] به پایین (گام [stepSp]) که [fits] آن را می‌پذیرد، با کف [minSp] — تا مبلغ همیشه
 * کامل (بی «…») دیده شود و فقط وقتی جا نمی‌شود کوچک شود.
 */
object FitTextRules {
    fun fit(maxSp: Float, minSp: Float, stepSp: Float = 0.5f, fits: (Float) -> Boolean): Float {
        require(stepSp > 0f && minSp <= maxSp)
        var size = maxSp
        while (size > minSp) {
            if (fits(size)) return size
            size = (size - stepSp).coerceAtLeast(minSp)
        }
        return minSp
    }
}
