package com.maymoney.app.ui.components

import java.io.File
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * UI-M4 (N14/B194، تأیید مالک ۲۰۲۶-۱۲-۳۱): «۳۳» و «۲۳۳» با ارقام متناسب وزیرمتن به هم می‌چسبیدند. فاصلهٔ میان رقم‌ها در خود قلم برنامه
 * است: هر رقم فارسی در هر سو [DIGIT_SIDE_BEARING_UNITS] واحد بیشتر فاصلهٔ کناری دارد (`tools/font/space-persian-digits.py`). این آزمون
 * جدول‌های `cmap`/`hmtx`/`glyf` هر سه وزن را مستقیم می‌خواند: فاصلهٔ جوهر میان دو «۳» و میان «۲۳» دست‌کم ۰٫۰۹۵em است (پیش‌تر ۰٫۰۷۲em
 * که در ۱۰–۱۲sp از فاصلهٔ دندانه‌های درون رقم کمتر بود) و حروف و رقم‌های لاتین دست نخورده‌اند.
 */
class DigitSpacingFontTest {
    private class Ttf(file: File) {
        private val b: ByteBuffer = ByteBuffer.wrap(file.readBytes())
        private val tables = HashMap<String, Int>()

        init {
            val n = b.getShort(4).toInt() and 0xFFFF
            for (i in 0 until n) {
                val rec = 12 + 16 * i
                val tag = String(ByteArray(4) { b.get(rec + it) }, Charsets.US_ASCII)
                tables[tag] = b.getInt(rec + 8)
            }
        }

        private fun u16(o: Int) = b.getShort(o).toInt() and 0xFFFF
        private fun s16(o: Int) = b.getShort(o).toInt()

        val unitsPerEm = u16(tables.getValue("head") + 18)
        private val longLoca = s16(tables.getValue("head") + 50) == 1
        private val metrics = u16(tables.getValue("hhea") + 34)

        /** شناسهٔ گلیف از زیرجدول یونیکد BMP (قالب ۴) `cmap`. */
        fun glyph(code: Int): Int {
            val cmap = tables.getValue("cmap")
            val count = u16(cmap + 2)
            val sub = (0 until count).map { cmap + 4 + 8 * it }
                .first { (u16(it) == 3 && u16(it + 2) == 1) || u16(it) == 0 }
                .let { cmap + b.getInt(it + 4) }
            check(u16(sub) == 4) { "cmap format ${u16(sub)}" }
            val segX2 = u16(sub + 6)
            val ends = sub + 14
            val starts = ends + segX2 + 2
            val deltas = starts + segX2
            val ranges = deltas + segX2
            for (i in 0 until segX2 / 2) {
                val end = u16(ends + 2 * i)
                if (code > end) continue
                val start = u16(starts + 2 * i)
                if (code < start) return 0
                val delta = s16(deltas + 2 * i)
                val rangeOffset = u16(ranges + 2 * i)
                if (rangeOffset == 0) return (code + delta) and 0xFFFF
                val g = u16(ranges + 2 * i + rangeOffset + 2 * (code - start))
                return if (g == 0) 0 else (g + delta) and 0xFFFF
            }
            return 0
        }

        fun advance(g: Int): Int = u16(tables.getValue("hmtx") + 4 * minOf(g, metrics - 1))

        /** xMin و xMax جعبهٔ گلیف از `glyf`. */
        fun xBounds(g: Int): Pair<Int, Int> {
            val loca = tables.getValue("loca")
            val off = if (longLoca) b.getInt(loca + 4 * g) else u16(loca + 2 * g) * 2
            val at = tables.getValue("glyf") + off
            return s16(at + 2) to s16(at + 6)
        }

        /** فاصلهٔ جوهر میان [a] و [b] پشت‌سرهم (فاصلهٔ کناری راست a + چپ b) بر حسب em. */
        fun inkGap(a: Char, b: Char): Float {
            val ga = glyph(a.code)
            val gb = glyph(b.code)
            val (_, aMax) = xBounds(ga)
            val (bMin, _) = xBounds(gb)
            return ((advance(ga) - aMax) + bMin).toFloat() / unitsPerEm
        }
    }

    private fun font(weight: String) = Ttf(File("src/main/res/font/vazirmatn_$weight.ttf"))

    @Test
    fun persianDigitsCarryExtraSideBearingSoThreesNeverTouch() {
        assertEquals(31, DIGIT_SIDE_BEARING_UNITS)
        for (weight in listOf("regular", "medium", "bold")) {
            val f = font(weight)
            for ((a, b) in listOf('۳' to '۳', '۲' to '۳', '۳' to '۲', '۲' to '۲')) {
                val gap = f.inkGap(a, b)
                assertTrue("$weight $a$b ink gap $gap em", gap >= 0.095f)
            }
        }
        // رقم‌های فارسی ۶۲ واحد (۲ × ۳۱) پهن‌تر از قلم اصلی؛ «ب» و «3» لاتین همان پهنای قلم اصلی.
        val bold = font("bold")
        assertEquals(1832, bold.advance(bold.glyph('ب'.code)))
        assertEquals(1175, bold.advance(bold.glyph('3'.code)))
        assertEquals(1390 + 2 * DIGIT_SIDE_BEARING_UNITS, bold.advance(bold.glyph('۳'.code)))
    }
}
