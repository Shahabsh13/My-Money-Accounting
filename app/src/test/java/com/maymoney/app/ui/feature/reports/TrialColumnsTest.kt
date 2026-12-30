package com.maymoney.app.ui.feature.reports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * B161 (تغییر ظاهری تأییدشدهٔ مالک ۲۰۲۶-۱۲-۳۰): ستون‌های مبلغ «ترازنامه آزمایشی» (جدول اصلی و پنجرهٔ «سرفصل / حساب») هرگز از پهنای
 * عدد/عنوان خود باریک‌تر نمی‌شوند؛ اگر جا نیست با ستون نام ثابت اسکرول افقی می‌خورند. تفاوت عمدی با WebView: سهم ۴۰٪ ستون اول
 * و `table-layout: fixed` پنجره ستون‌ها را از عدد باریک‌تر می‌کرد و رقم‌ها روی هم می‌افتادند.
 */
class TrialColumnsTest {
    @Test
    fun mainTableNeverNarrowsAMoneyColumnBelowItsContent() {
        // گوشی مالک: ستون اول کوتاه (۸۰)، یک ستون مبلغ بلند (۱۳۰). WebView: اول = ۴۰٪ × ۳۶۱ = ۱۴۴٫۴ و هر ستون (۳۶۱ − ۱۴۴٫۴) / ۴ = ۵۴٫۱.
        // (داده باید در ۳۶۱ جا شود: ۸۰ + ۲۸۰ = ۳۶۰ ≤ ۳۶۱؛ دادهٔ پیشین ۸۰ + ۳۱۰ = ۳۹۰ شاخهٔ اسکرول را می‌آزمود که پایین‌تر آزموده می‌شود.)
        val content = listOf(50f, 50f, 130f, 50f)
        val cols = trialColumns(361f, 80f, content, 0.4f)
        content.forEachIndexed { i, c -> assertTrue("ستون $i: ${cols.numbers[i]} < $c", cols.numbers[i] >= c - 0.001f) }
        assertEquals(361f, cols.first + cols.numbersTotal, 0.01f)
        assertTrue(cols.first >= 80f)
        assertTrue("ستون بلند از سهم برابر WebView (۵۴٫۱) پهن‌تر است", cols.numbers[2] >= 130f - 0.001f && (361f - 361f * 0.4f) / 4 < 130f)
        // یک ستون اضافه که دیگر جا نمی‌شود ⇒ پهنای محتوا (اسکرول)، نه فشردن.
        val over = trialColumns(361f, 80f, listOf(60f, 60f, 130f, 60f), 0.4f)
        assertEquals(listOf(60f, 60f, 130f, 60f), over.numbers)
        assertEquals(80f, over.first, 0.0f)
        // جای کافی: همان سهم ۴۰٪ و ستون‌های برابر (بی تغییر نسبت به پیش).
        val roomy = trialColumns(361f, 80f, listOf(40f, 40f), 0.4f)
        assertEquals(361f * 0.4f, roomy.first, 0.01f)
        assertEquals(roomy.numbers[0], roomy.numbers[1], 0.01f)
        // جا نیست: پهنای محتوا (اسکرول افقی، ستون اول ثابت).
        val wide = trialColumns(361f, 120f, listOf(110f, 110f, 120f, 115f), 0.4f)
        assertEquals(listOf(110f, 110f, 120f, 115f), wide.numbers)
        assertEquals(120f, wide.first, 0.0f)
    }

    @Test
    fun groupModalKeepsTheCssNameColumnAndScrollsMoneyColumns() {
        val table = 391f
        val first = table * 0.58f
        val cols = trialFixedFirstColumns(table, first, listOf(95f, 120f))
        assertEquals(first, cols.first, 0.0f)
        assertEquals(listOf(95f, 120f), cols.numbers)
        assertTrue(cols.first + cols.numbersTotal > table) // اسکرول افقی
        val fits = trialFixedFirstColumns(table, table * 0.38f, listOf(40f, 40f, 40f, 40f))
        fits.numbers.forEach { assertEquals((table - table * 0.38f) / 4, it, 0.01f) }
    }
}
