package com.maymoney.app.lock

import com.maymoney.app.data.repository.BankLogoRepositoryImpl
import com.maymoney.app.domain.usecase.payambank.SmsBankCatalog
import com.maymoney.app.domain.usecase.payambank.SmsBankLogos
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** N27: نگاشت نام بانک کارت پیامک ⇒ کلید لوگوی `assets/native/bank-logos.json` (شناسهٔ پردازشگر، سپس «بانک X»). */
class SmsBankLogosTest {
    private val keys: Set<String> by lazy {
        val f = listOf("src/main/assets/native/bank-logos.json", "app/src/main/assets/native/bank-logos.json").map(::File).first { it.exists() }
        BankLogoRepositoryImpl.parse(f.readText()).keys
    }

    @Test
    fun everyMappedParserBankHasALogoInTheAsset() {
        SmsBankLogos.BY_ID.values.forEach { assertTrue(it, it in keys) }
        // هر بانک کتابخانه جز ویپاد (بی لوگوی جدا) نگاشت دارد.
        assertEquals(SmsBankCatalog.banks.map { it.id }.filter { it != "vpod" }.toSet(), SmsBankLogos.BY_ID.keys)
    }

    @Test
    fun namesResolveByParserIdThenBankPrefix() {
        assertEquals("ملی", SmsBankLogos.keyFor("بانک ملی ایران"))
        assertEquals("صادرات", SmsBankLogos.keyFor("بانک صادرات ایران"))
        assertEquals("بلوبانک", SmsBankLogos.keyFor("بلوبانک"))
        assertEquals("پست بانک", SmsBankLogos.keyFor("پست بانک ایران"))
        assertEquals("ملت", SmsBankLogos.keyFor("بانک ملت"))
        assertEquals("ملی", SmsBankLogos.keyFor("بانک ملی"))
        assertEquals("شتاب", SmsBankLogos.keyFor("بانک شتاب")) // نامزد؛ لوگو نیست ⇒ آیکون عمومی
        assertTrue("شتاب" !in keys)
        assertNull(SmsBankLogos.keyFor("ویپاد"))
        assertNull(SmsBankLogos.keyFor(null))
        assertNull(SmsBankLogos.keyFor("  "))
    }
}
