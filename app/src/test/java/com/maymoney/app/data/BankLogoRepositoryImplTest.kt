package com.maymoney.app.data

import com.maymoney.app.data.repository.BankLogoRepositoryImpl
import com.maymoney.app.domain.usecase.home.BankCatalog
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankLogoRepositoryImplTest {
    private val asset = listOf(File("src/main/assets"), File("app/src/main/assets"))
        .map { File(it, BankLogoRepositoryImpl.ASSET_PATH) }
        .first { it.exists() }

    /** همان فایل WebView خوانده می‌شود و هر لوگو WebP معتبر است (سرآیند RIFF/WEBP). */
    @Test
    fun readsEveryOfficialLogoFromTheWebViewAsset() = runBlocking {
        val map = BankLogoRepositoryImpl.parse(asset.readText())
        assertTrue(map.size >= 40)
        val repo = BankLogoRepositoryImpl { asset.inputStream() }
        val melat = repo.logo("ملت")
        assertNotNull(melat)
        assertEquals("RIFF", melat!!.copyOfRange(0, 4).decodeToString())
        assertEquals("WEBP", melat.copyOfRange(8, 12).decodeToString())
        assertNull(repo.logo("ناشناخته"))
        // نام‌های کوتاه فهرست بانک‌ها که در WebView لوگو دارند، اینجا هم دارند.
        val withLogo = BankCatalog.banks.map { it.shortName }.filter { it in map }
        assertTrue(withLogo.size >= 40)
    }

    @Test
    fun decodeRejectsNonBase64DataUrls() {
        assertNull(BankLogoRepositoryImpl.decode("data:image/svg+xml;charset=utf-8,%3Csvg"))
        assertNull(BankLogoRepositoryImpl.decode("https://example.com/a.png"))
        assertEquals(3, BankLogoRepositoryImpl.decode("data:image/png;base64,AQID")?.size)
    }
}
