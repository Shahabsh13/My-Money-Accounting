package com.maymoney.app.domain.usecase.exports

/**
 * نویسندهٔ zip «ذخیره‌شده» (بی فشرده‌سازی) دقیقاً مثل CFB/zip درون SheetJS 0.18.5 (`td` با `type: "array"`): سرآیند محلی نسخهٔ ۲۰، پرچم
 * و روش ۰، تاریخ/ساعت صفر (1980-00-00)، CRC-32 و اندازه‌ها، نام UTF-8؛ فهرست مرکزی با «ساخته‌شده با» ۰ و ویژگی‌های صفر؛ پایان فهرست
 * بی توضیح. ترتیب بخش‌ها همان ترتیب ورودی است. Kotlin خالص (بی `java.util.zip`).
 */
object ZipStoreWriter {
    private val table = IntArray(256).also { t ->
        for (n in 0 until 256) {
            var c = n
            repeat(8) { c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1 }
            t[n] = c
        }
    }

    /** CRC-32 (چندجمله‌ای IEEE، همان `crc32` zip). */
    fun crc32(data: ByteArray): Int {
        var c = -1
        for (b in data) c = table[(c xor b.toInt()) and 0xFF] xor (c ushr 8)
        return c.inv()
    }

    /** بستهٔ zip از (نام، بایت‌ها) به همان ترتیب. */
    fun write(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = Bytes()
        val central = Bytes()
        for ((name, data) in entries) {
            val nameBytes = name.encodeToByteArray()
            val crc = crc32(data)
            val offset = out.size
            out.int(0x04034b50); out.short(20); out.short(0); out.short(0); out.short(0); out.short(0)
            out.int(crc); out.int(data.size); out.int(data.size); out.short(nameBytes.size); out.short(0)
            out.bytes(nameBytes); out.bytes(data)
            central.int(0x02014b50); central.short(0); central.short(20); central.short(0); central.short(0); central.short(0); central.short(0)
            central.int(crc); central.int(data.size); central.int(data.size); central.short(nameBytes.size); central.short(0); central.short(0)
            central.short(0); central.short(0); central.int(0); central.int(offset)
            central.bytes(nameBytes)
        }
        val centralOffset = out.size
        val centralBytes = central.toByteArray()
        out.bytes(centralBytes)
        out.int(0x06054b50); out.short(0); out.short(0); out.short(entries.size); out.short(entries.size)
        out.int(centralBytes.size); out.int(centralOffset); out.short(0)
        return out.toByteArray()
    }

    private class Bytes {
        private var buf = ByteArray(4096)
        var size = 0
            private set

        private fun ensure(n: Int) {
            if (size + n > buf.size) buf = buf.copyOf(maxOf(buf.size * 2, size + n))
        }

        fun short(v: Int) { ensure(2); buf[size++] = v.toByte(); buf[size++] = (v ushr 8).toByte() }

        fun int(v: Int) { short(v and 0xFFFF); short(v ushr 16) }

        fun bytes(b: ByteArray) { ensure(b.size); b.copyInto(buf, size); size += b.size }

        fun toByteArray(): ByteArray = buf.copyOf(size)
    }
}
