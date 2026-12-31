package com.maymoney.app.update

import com.maymoney.app.domain.model.UpdateRelease
import com.maymoney.app.domain.usecase.update.UpdateRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** N30: خواندن پاسخ `releases/latest`، قرارداد نام فایل APK، مقایسهٔ نسخه، فاصلهٔ بررسی و اندازه. */
class UpdateRulesTest {
    private fun json(tag: String = "v2.0.0", assets: String, draft: Boolean = false, pre: Boolean = false, body: String = "## تغییرات\\r\\n- **قفل** بهتر\\r\\n\\r\\n\\r\\n- پیامک") = """
        {"url":"x","tag_name":"$tag","name":"My Money $tag","draft":$draft,"prerelease":$pre,"body":"$body","assets":[$assets],"extra":{"a":1}}
    """.trimIndent()

    private val apk = """{"name":"MyMoney-2.0.0-15.apk","size":12345678,"browser_download_url":"https://github.com/Shahabsh13/My-Money-Accounting/releases/download/v2.0.0/MyMoney-2.0.0-15.apk"}"""

    @Test
    fun parsesTheConventionalAsset() {
        val r = com.maymoney.app.data.mapper.UpdateReleaseJsonMapper.parse(json(assets = """{"name":"notes.txt","size":3,"browser_download_url":"https://x/notes.txt"},$apk"""))!!
        assertEquals("v2.0.0", r.tag)
        assertEquals("2.0.0", r.versionName)
        assertEquals(15, r.versionCode)
        assertEquals("MyMoney-2.0.0-15.apk", r.apkName)
        assertEquals(12_345_678L, r.apkSize)
        assertTrue(r.apkUrl.startsWith("https://github.com/"))
        assertEquals("تغییرات\n• قفل بهتر\n\n• پیامک", r.notes)
        assertEquals("15", r.key)
        assertEquals("update:15", UpdateRules.target(r))
    }

    @Test
    fun nonConventionalApkFallsBackToTheTagAndDraftsOrBrokenJsonAreIgnored() {
        val r = com.maymoney.app.data.mapper.UpdateReleaseJsonMapper.parse(json(tag = "v2.1", assets = """{"name":"app-nativeApp.apk","size":10,"browser_download_url":"https://x/app.apk"}"""))!!
        assertEquals("2.1", r.versionName)
        assertNull(r.versionCode)
        assertEquals("2.1", r.key)
        assertNull(com.maymoney.app.data.mapper.UpdateReleaseJsonMapper.parse(json(assets = apk, draft = true)))
        assertNull(com.maymoney.app.data.mapper.UpdateReleaseJsonMapper.parse(json(assets = apk, pre = true)))
        assertNull(com.maymoney.app.data.mapper.UpdateReleaseJsonMapper.parse(json(assets = """{"name":"src.zip","size":1,"browser_download_url":"https://x/s.zip"}""")))
        assertNull(com.maymoney.app.data.mapper.UpdateReleaseJsonMapper.parse(json(assets = """{"name":"a.apk","size":1,"browser_download_url":"http://insecure/a.apk"}""")))
        assertNull(com.maymoney.app.data.mapper.UpdateReleaseJsonMapper.parse("{not json"))
        assertNull(com.maymoney.app.data.mapper.UpdateReleaseJsonMapper.parse(null))
        assertNull(com.maymoney.app.data.mapper.UpdateReleaseJsonMapper.parse("""{"message":"API rate limit exceeded"}"""))
    }

    private fun rel(name: String, code: Int?) = UpdateRelease("v$name", name, code, "", "https://x/a.apk", "a.apk", 1)

    @Test
    fun versionComparison() {
        assertTrue(UpdateRules.isNewer(rel("2.0.0", 15), 14, "1.2.2"))
        assertFalse(UpdateRules.isNewer(rel("2.0.0", 15), 15, "2.0.0"))
        assertFalse("code decides when present", UpdateRules.isNewer(rel("9.9.9", 14), 15, "2.0.0"))
        assertTrue(UpdateRules.isNewer(rel("2.0.1", null), 15, "2.0.0"))
        assertFalse(UpdateRules.isNewer(rel("2.0.0", null), 15, "2.0.0-native-debug"))
        assertTrue(UpdateRules.compareNames("2.10.0", "2.9.9") > 0)
        assertTrue(UpdateRules.compareNames("v2.0", "2.0.0") == 0)
        assertTrue(UpdateRules.compareNames("1.2.2", "2.0.0") < 0)
    }

    @Test
    fun checkIntervalProgressAndSize() {
        val h = 60 * 60 * 1000L
        assertTrue(UpdateRules.due(10 * h, null))
        assertFalse(UpdateRules.due(10 * h, 5 * h))
        assertTrue(UpdateRules.due(10 * h, 4 * h))
        assertTrue("clock moved back", UpdateRules.due(10 * h, 11 * h))
        assertTrue(UpdateRules.sizeOk(100, 100))
        assertFalse(UpdateRules.sizeOk(99, 100))
        assertTrue(UpdateRules.sizeOk(5, 0))
        assertFalse(UpdateRules.sizeOk(0, 0))
        assertEquals("نسخهٔ ۲.۰.۰ آماده است", UpdateRules.title("2.0.0"))
        assertEquals("۱٫۰ از ۲٫۰ مگابایت", UpdateRules.progressText(1_048_576, 2_097_152))
    }
}
