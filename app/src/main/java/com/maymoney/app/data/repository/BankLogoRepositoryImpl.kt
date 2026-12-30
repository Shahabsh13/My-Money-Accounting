package com.maymoney.app.data.repository

import com.maymoney.app.domain.repository.BankLogoRepository
import java.io.InputStream
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * لوگوهای رسمی بانک‌ها. از فاز D (D-2) از فایل بومی `assets/native/bank-logos.json` (همان شیء
 * `window.__HESABNO_OFFICIAL_BANK_LOGOS = {...}` اسکریپت مرجع WebView `src/scripts/066-inline.js`، ساخته با
 * `tools/js/native-bank-logos.cjs` و هم‌سنجیده با آزمون تازگی) تا زمان اجرا هیچ فایل WebView نخواند. یک‌بار خوانده و نگه داشته می‌شود.
 */
class BankLogoRepositoryImpl(private val open: () -> InputStream) : BankLogoRepository {
    private val mutex = Mutex()
    private var cache: Map<String, String>? = null

    override suspend fun logo(shortName: String): ByteArray? {
        val dataUrl = load()[shortName] ?: return null
        return decode(dataUrl)
    }

    override suspend fun keys(): List<String> = load().keys.toList()

    private suspend fun load(): Map<String, String> = mutex.withLock {
        cache ?: withContext(Dispatchers.IO) { parse(open().use { it.readBytes().decodeToString() }) }.also { cache = it }
    }

    companion object {
        const val ASSET_PATH = "native/bank-logos.json"

        /** متن JSON (یا اسکریپت مرجع با همان شیء) → نگاشت نام کوتاه به data URL. */
        fun parse(script: String): Map<String, String> {
            val start = script.indexOf('{')
            val end = script.lastIndexOf('}')
            if (start < 0 || end <= start) return emptyMap()
            val json = Json.parseToJsonElement(script.substring(start, end + 1)) as? JsonObject ?: return emptyMap()
            return json.mapNotNull { (key, value) -> (value as? JsonPrimitive)?.takeIf { it.isString }?.let { key to it.content } }.toMap()
        }

        /** `data:image/...;base64,` → بایت‌ها؛ قالب دیگر null. */
        @OptIn(ExperimentalEncodingApi::class)
        fun decode(dataUrl: String): ByteArray? {
            val marker = ";base64,"
            val index = dataUrl.indexOf(marker)
            if (!dataUrl.startsWith("data:image/") || index < 0) return null
            return runCatching { Base64.decode(dataUrl.substring(index + marker.length)) }.getOrNull()
        }
    }
}
