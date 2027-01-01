package com.maymoney.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** B238: بزرگ‌ترین قلمی که جا می‌شود، با کف؛ متن کوتاه همان اندازهٔ کامل را نگه می‌دارد. */
class FitTextRulesTest {
    @Test
    fun keepsTheFullSizeWhenItFits() = assertEquals(14f, FitTextRules.fit(14f, 8f) { true })

    @Test
    fun shrinksInHalfSpStepsUntilItFits() {
        // پهنای هر sp = ۱۰ واحد و جای در دسترس ۱۱۵ ⇒ ۱۱٫۵.
        assertEquals(11.5f, FitTextRules.fit(14f, 8f) { it * 10f <= 115f })
    }

    @Test
    fun neverGoesBelowTheFloor() = assertEquals(8f, FitTextRules.fit(14f, 8f) { false })
}
