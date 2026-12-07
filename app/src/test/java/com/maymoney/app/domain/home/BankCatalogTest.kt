package com.maymoney.app.domain.home

import com.maymoney.app.domain.model.BankBalance
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.usecase.home.BankCatalog
import com.maymoney.app.domain.usecase.home.GetHomeBanksUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BankCatalogTest {
    /** `yk`: ترتیب regexها مهم است (بلوبانک پیش از سامان، «تجارت الکترونیک» پیش از تجارت، استثنای شهریور و مهر با رقم). */
    @Test
    fun findsBanksLikeCore() {
        val cases = mapOf(
            "ملت" to "ملت", "بانک ملی" to "ملی", "بلوبانک" to "بلوبانک", "Mellat" to "ملت",
            "بانک دی" to "دی", "تجارت الکترونیک پارسیان" to "پارسیان", "تاپ" to "تاپ", "بانک تجارت" to "تجارت",
            "مهر ایران" to "مهر ایران", "مهر اقتصاد" to "مهر اقتصاد", "توسعه تعاون" to "توسعه تعاون",
            "موسسه توسعه" to "توسعه", "رفاه کارگران" to "رفاه", "ثامن الحجج" to "ثامن الحجج", "سایر" to "سایر",
        )
        cases.forEach { (name, short) -> assertEquals(name, short, BankCatalog.find(name)?.shortName) }
        assertEquals("شهر", BankCatalog.find("شهریور")?.shortName)
        assertNull(BankCatalog.find(""))
        assertNull(BankCatalog.find("کیف پول"))
        assertEquals(43, BankCatalog.banks.size)
        assertEquals(0xFFFDECEF, BankCatalog.find("ملت")?.background)
    }

    @Test
    fun homeBanksUseLogoAndColor() = runBlocking {
        val logo = byteArrayOf(1, 2, 3)
        val repo = object : BankLogoRepository {
            override suspend fun logo(shortName: String) = if (shortName == "ملت") logo else null
        }
        val rows = GetHomeBanksUseCase(repo)(listOf(BankBalance("ملت", 10), BankBalance("کیف", -5), BankBalance("بانک ملی", 0)))
        assertArrayEquals(logo, rows[0].logo)
        assertEquals(0xFFFDECEF, rows[0].background)
        assertNull(rows[1].logo)
        assertEquals(0xFFF1F5F9, rows[1].background)
        assertEquals(-5L, rows[1].balance)
        assertNull(rows[2].logo)
        assertEquals(0xFFFEF9E7, rows[2].background)
    }
}
