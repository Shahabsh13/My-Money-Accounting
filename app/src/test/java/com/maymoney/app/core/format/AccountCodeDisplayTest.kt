package com.maymoney.app.core.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * B197 (N21): کد حساب هیچ‌جا نشان داده نمی‌شود — برگردان قاعدهٔ متنی 099 (`isCode`، `detailCount`) با پنهان کردن برچسب «کد» بی‌مقدار.
 */
class AccountCodeDisplayTest {
    @Test
    fun codeLabelsAreHidden() {
        listOf(
            "کد 140506", "کد ۱۴۰۵۰۶", "کد: 51205", "کد ریشه ۵", "کدینگ سرفصل: ۵", "کد سرفصل 120", "کد تفصیلی 1101",
            "کد ۵۰۱ • ۰ زیرمجموعه", "کد • ۰ زیرمجموعه", "کد", "کد 520 (فاقد حساب تفصیلی)", "کد 52 / 3",
        ).forEach { assertNull(it, AccountCodeDisplay.visible(it)) }
    }

    @Test
    fun detailCountsBecomeTafsiliN() {
        assertEquals("تفصیلی ۲", AccountCodeDisplay.visible("۲ حساب تفصیلی"))
        assertEquals("تفصیلی ۱", AccountCodeDisplay.visible("۱ زیرمجموعه"))
        assertEquals("تفصیلی ۳", AccountCodeDisplay.visible("کد ۵ • ۳ زیرمجموعه"))
        assertEquals("تفصیلی ۱۲", AccountCodeDisplay.visible("12 حساب تفصیلی"))
        assertEquals("تفصیلی ۴", AccountCodeDisplay.detailCount(4))
        // شمار صفر شمارش نیست (099)
        assertEquals("۰ زیرمجموعه", AccountCodeDisplay.visible("۰ زیرمجموعه"))
    }

    @Test
    fun otherTextIsUnchanged() {
        listOf("میلی گلد", "۹ سرفصل", "کدام حساب؟", "کد کاربر: HN-84920 تست", "نام یا کد شعبه (اختیاری)", "۳ حساب کل", "").forEach {
            assertEquals(it, AccountCodeDisplay.visible(it))
        }
        assertNull(AccountCodeDisplay.visible(null))
    }
}
