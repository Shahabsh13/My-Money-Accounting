package com.maymoney.app.data.cloud

import com.maymoney.app.domain.model.CloudBackupFile
import com.maymoney.app.domain.model.CloudDriveException
import com.maymoney.app.domain.repository.CloudDriveRepository
import java.io.IOException
import java.net.URLEncoder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * N20: Drive REST v3 مستقیم با توکن دسترسی (دامنهٔ `drive.appdata`؛ فقط پوشهٔ پنهان برنامه `appDataFolder`، کاربر و برنامه‌های دیگر آن را
 * نمی‌بینند). فهرست، بارگذاری چندبخشی (`multipart/related`)، دریافت (`alt=media`) و حذف. خطاها ⇒ [CloudDriveException]: بی‌شبکه/۴۲۹/۵xx =
 * NETWORK (نرم، دوباره تلاش)، ۴۰۱ و ۴۰۳ مجوز = AUTH، بقیه SERVER.
 */
class DriveAppDataClient(
    private val transport: HttpTransport,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : CloudDriveRepository {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun list(token: String): List<CloudBackupFile> = withContext(io) {
        val out = ArrayList<CloudBackupFile>()
        var pageToken: String? = null
        var pages = 0
        do {
            val query = buildString {
                append("spaces=appDataFolder")
                append("&fields=").append(enc("nextPageToken,files(id,name,modifiedTime,size)"))
                append("&pageSize=100")
                append("&orderBy=").append(enc("modifiedTime desc"))
                pageToken?.let { append("&pageToken=").append(enc(it)) }
            }
            val root = parse(call(HttpRequest("GET", "$FILES?$query", auth(token))))
            (root["files"] as? JsonArray)?.forEach { e -> (e as? JsonObject)?.let { file(it) }?.let(out::add) }
            pageToken = (root["nextPageToken"] as? JsonPrimitive)?.content?.takeIf { it.isNotEmpty() }
            pages++
        } while (pageToken != null && pages < MAX_PAGES)
        out
    }

    override suspend fun upload(token: String, name: String, text: String): CloudBackupFile = withContext(io) {
        val metadata = buildJsonObject {
            put("name", name)
            put("mimeType", MIME_JSON)
            put("parents", buildJsonArray { add(JsonPrimitive("appDataFolder")) })
        }.toString()
        val body = buildString {
            append("--").append(BOUNDARY).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadata).append("\r\n")
            append("--").append(BOUNDARY).append("\r\n")
            append("Content-Type: ").append(MIME_JSON).append("\r\n\r\n")
            append(text).append("\r\n")
            append("--").append(BOUNDARY).append("--\r\n")
        }.toByteArray(Charsets.UTF_8)
        val headers = auth(token) + ("Content-Type" to "multipart/related; boundary=$BOUNDARY")
        val root = parse(call(HttpRequest("POST", "$UPLOAD?uploadType=multipart&fields=${enc("id,name,modifiedTime,size")}", headers, body)))
        file(root) ?: throw CloudDriveException(CloudDriveException.Kind.SERVER, "upload answered without a file id")
    }

    override suspend fun download(token: String, id: String): String = withContext(io) {
        call(HttpRequest("GET", "$FILES/${enc(id)}?alt=media", auth(token))).text()
    }

    override suspend fun delete(token: String, id: String) = withContext(io) {
        val response = send(HttpRequest("DELETE", "$FILES/${enc(id)}", auth(token)))
        if (response.code == 404) return@withContext
        check(response)
        Unit
    }

    private fun auth(token: String) = mapOf("Authorization" to "Bearer $token", "Accept" to "application/json")

    private fun send(request: HttpRequest): HttpResponse = try {
        transport.execute(request)
    } catch (e: IOException) {
        throw CloudDriveException(CloudDriveException.Kind.NETWORK, e.message ?: "network", e)
    }

    private fun call(request: HttpRequest): HttpResponse = send(request).also(::check)

    private fun check(response: HttpResponse) {
        val code = response.code
        if (code in 200..299) return
        val reason = runCatching {
            val error = (json.parseToJsonElement(response.text()) as JsonObject)["error"] as? JsonObject
            ((error?.get("errors") as? JsonArray)?.firstOrNull() as? JsonObject)?.get("reason")?.let { (it as JsonPrimitive).content }
                ?: (error?.get("status") as? JsonPrimitive)?.content
        }.getOrNull().orEmpty()
        val kind = when {
            code == 401 -> CloudDriveException.Kind.AUTH
            code == 403 && reason in RATE_REASONS -> CloudDriveException.Kind.NETWORK
            code == 403 -> CloudDriveException.Kind.AUTH
            code == 408 || code == 429 || code >= 500 -> CloudDriveException.Kind.NETWORK
            else -> CloudDriveException.Kind.SERVER
        }
        throw CloudDriveException(kind, "drive http $code $reason".trim())
    }

    private fun parse(response: HttpResponse): JsonObject = runCatching { json.parseToJsonElement(response.text()) as JsonObject }
        .getOrElse { throw CloudDriveException(CloudDriveException.Kind.SERVER, "drive answered with non-JSON") }

    private fun file(o: JsonObject): CloudBackupFile? {
        val id = (o["id"] as? JsonPrimitive)?.content?.takeIf { it.isNotEmpty() } ?: return null
        return CloudBackupFile(
            id = id,
            name = (o["name"] as? JsonPrimitive)?.content.orEmpty(),
            modifiedMillis = (o["modifiedTime"] as? JsonPrimitive)?.content?.let(::rfc3339Millis) ?: 0L,
            sizeBytes = (o["size"] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L,
        )
    }

    companion object {
        const val FILES = "https://www.googleapis.com/drive/v3/files"
        const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"
        const val MIME_JSON = "application/json"
        const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        private const val BOUNDARY = "mymoney-n20-boundary-7f3a9c"
        private const val MAX_PAGES = 10
        private val RATE_REASONS = setOf("rateLimitExceeded", "userRateLimitExceeded", "RESOURCE_EXHAUSTED")

        private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8").replace("+", "%20")

        /** `2026-12-31T14:23:45.123Z` (یا با `+03:30`) ⇒ میلی‌ثانیه؛ نامعتبر ⇒ null. بی java.time (minSdk 24). */
        fun rfc3339Millis(text: String): Long? {
            val m = Regex("^(\\d{4})-(\\d{2})-(\\d{2})T(\\d{2}):(\\d{2}):(\\d{2})(?:\\.(\\d{1,9}))?(Z|[+-]\\d{2}:\\d{2})$").matchEntire(text.trim())
                ?: return null
            val g = m.groupValues
            val cal = java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(g[1].toInt(), g[2].toInt() - 1, g[3].toInt(), g[4].toInt(), g[5].toInt(), g[6].toInt())
            }
            val millis = g[7].padEnd(3, '0').take(3).toIntOrNull() ?: 0
            val offset = if (g[8] == "Z") 0 else {
                val sign = if (g[8][0] == '-') -1 else 1
                sign * (g[8].substring(1, 3).toInt() * 60 + g[8].substring(4, 6).toInt()) * 60_000
            }
            return cal.timeInMillis + millis - offset
        }
    }
}
