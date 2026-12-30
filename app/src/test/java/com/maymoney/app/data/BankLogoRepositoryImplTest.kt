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

    /** فایل بومی لوگوها (فاز D، D-2؛ پیش‌تر همان فایل WebView) خوانده می‌شود و هر لوگو WebP معتبر است (سرآیند RIFF/WEBP). */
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

    /** فاز D (D-2): فایل بومی همان شیء اسکریپت مرجع WebView است (همان کلیدها به همان ترتیب و همان data URLها). */
    @Test
    fun nativeAssetEqualsTheWebViewLogoScript() {
        val reference = listOf("../webview-reference/assets/src/scripts/066-inline.js", "webview-reference/assets/src/scripts/066-inline.js")
            .map(::File).first { it.exists() }
        val native = BankLogoRepositoryImpl.parse(asset.readText())
        val webView = BankLogoRepositoryImpl.parse(reference.readText())
        assertEquals(webView.keys.toList(), native.keys.toList())
        assertEquals(webView, native)
        assertEquals("native/bank-logos.json", BankLogoRepositoryImpl.ASSET_PATH)
    }

    @Test
    fun decodeRejectsNonBase64DataUrls() {
        assertNull(BankLogoRepositoryImpl.decode("data:image/svg+xml;charset=utf-8,%3Csvg"))
        assertNull(BankLogoRepositoryImpl.decode("https://example.com/a.png"))
        assertEquals(3, BankLogoRepositoryImpl.decode("data:image/png;base64,AQID")?.size)
    }
}
