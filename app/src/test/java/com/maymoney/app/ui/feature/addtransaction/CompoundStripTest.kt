package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.core.format.Numbers
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * N19 (نمونهٔ طراحی ۵، تأیید مالک ۲۰۲۶-۱۲-۳۱ ۰۹:۴۸): متن نوار باریک تراز سند مرکب — تراز، ناتراز با طرف بزرگ‌تر، ناتراز بی اختلاف.
 */
class CompoundStripTest {
    private val money: (Long) -> String = { Numbers.formatMoney(it.toDouble(), null) }

    @Test
    fun balancedShowsOneGreenLine() {
        assertEquals("سند تراز است ✓" to null, AddTransactionFormatter.compoundStrip(true, 7_000_450, 7_000_450, money))
    }

    @Test
    fun unbalancedShowsDifferenceAndLargerSide() {
        assertEquals(
            "اختلاف ۱۵۰,۰۰۰ ریال" to "سرفصل‌ها بیشتر",
            AddTransactionFormatter.compoundStrip(false, 250_000, 100_000, money),
        )
        assertEquals(
            "اختلاف ۱۵۰,۰۰۰ ریال" to "بانک/صندوق بیشتر",
            AddTransactionFormatter.compoundStrip(false, 100_000, 250_000, money),
        )
    }

    @Test
    fun unbalancedWithoutDifferenceKeepsTheWordUnbalanced() {
        // ردیف ناقص یا هر دو جمع صفر: تراز نیست ولی اختلاف هم ندارد.
        assertEquals("ناتراز" to null, AddTransactionFormatter.compoundStrip(false, 0, 0, money))
        assertEquals("ناتراز" to null, AddTransactionFormatter.compoundStrip(false, 250_000, 250_000, money))
    }
}
