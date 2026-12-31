package com.maymoney.app.cloud

import com.maymoney.app.data.cloud.DriveAppDataClient
import com.maymoney.app.data.cloud.HttpRequest
import com.maymoney.app.data.cloud.HttpResponse
import com.maymoney.app.data.cloud.HttpTransport
import com.maymoney.app.domain.model.CloudDriveException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** N20: کلاینت Drive REST v3 با لایهٔ HTTP ساختگی — درخواست‌ها، تجزیهٔ پاسخ و نگاشت خطاها (شبکه نرم، ۴۰۱ ورود دوباره). */
class DriveAppDataClientTest {
    private class Fake(val answer: (HttpRequest) -> HttpResponse) : HttpTransport {
        val requests = mutableListOf<HttpRequest>()
        override fun execute(request: HttpRequest): HttpResponse { requests += request; return answer(request) }
    }

    private fun ok(body: String) = HttpResponse(200, body.toByteArray())
    private fun client(f: Fake) = DriveAppDataClient(f, Dispatchers.Unconfined)

    @Test
    fun listReadsTheAppDataFolderWithPaging() = runBlocking {
        val fake = Fake { r ->
            if ("pageToken=p2" in r.url) {
                ok("""{"files":[{"id":"c","name":"MyMoney_1405-10-08_09-00.json","modifiedTime":"2026-12-29T05:30:00Z","size":"10"}]}""")
            } else {
                ok("""{"nextPageToken":"p2","files":[{"id":"a","name":"MyMoney_1405-10-10_17-53.json","modifiedTime":"2026-12-31T14:23:45.123Z","size":"2048"},{"id":"b","name":"x"}]}""")
            }
        }
        val files = client(fake).list("tok")
        assertEquals(listOf("a", "b", "c"), files.map { it.id })
        assertEquals(2048L, files[0].sizeBytes)
        assertEquals(DriveAppDataClient.rfc3339Millis("2026-12-31T14:23:45.123Z"), files[0].modifiedMillis)
        val first = fake.requests.first()
        assertEquals("GET", first.method)
        assertTrue(first.url.startsWith("https://www.googleapis.com/drive/v3/files?spaces=appDataFolder"))
        assertEquals("Bearer tok", first.headers["Authorization"])
        assertEquals(2, fake.requests.size)
    }

    @Test
    fun uploadSendsMultipartIntoAppDataFolder() = runBlocking {
        val fake = Fake { ok("""{"id":"new","name":"MyMoney_1405-10-10_17-53.json","modifiedTime":"2026-12-31T14:23:45Z","size":"5"}""") }
        val f = client(fake).upload("tok", "MyMoney_1405-10-10_17-53.json", "{\"a\":\"ریال\"}")
        assertEquals("new", f.id)
        val r = fake.requests.single()
        assertEquals("POST", r.method)
        assertTrue(r.url.startsWith("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"))
        assertTrue(r.headers.getValue("Content-Type").startsWith("multipart/related; boundary="))
        val body = r.body!!.toString(Charsets.UTF_8)
        assertTrue(body.contains("\"parents\":[\"appDataFolder\"]"))
        assertTrue(body.contains("\"name\":\"MyMoney_1405-10-10_17-53.json\""))
        assertTrue(body.contains("{\"a\":\"ریال\"}"))
    }

    @Test
    fun downloadAndDelete() = runBlocking {
        val fake = Fake { r -> if (r.method == "DELETE") HttpResponse(if ("gone" in r.url) 404 else 204, ByteArray(0)) else ok("{\"backup\":1}") }
        val c = client(fake)
        assertEquals("{\"backup\":1}", c.download("tok", "id 1"))
        assertTrue(fake.requests[0].url.endsWith("/files/id%201?alt=media"))
        c.delete("tok", "a")
        c.delete("tok", "gone") // ۴۰۴ = از پیش حذف‌شده، خطا نیست
        assertEquals(listOf("GET", "DELETE", "DELETE"), fake.requests.map { it.method })
    }

    private fun kindOf(block: suspend () -> Unit): CloudDriveException.Kind = runBlocking {
        try { block(); fail("expected CloudDriveException"); error("") } catch (e: CloudDriveException) { e.kind }
    }

    @Test
    fun errorsMapToSoftNetworkAuthOrServer() {
        val offline = client(Fake { throw IOException("Unable to resolve host www.googleapis.com") })
        assertEquals(CloudDriveException.Kind.NETWORK, kindOf { offline.list("t") })
        fun status(code: Int, body: String = "{}") = client(Fake { HttpResponse(code, body.toByteArray()) })
        assertEquals(CloudDriveException.Kind.AUTH, kindOf { status(401).list("t") })
        assertEquals(CloudDriveException.Kind.AUTH, kindOf { status(403, """{"error":{"errors":[{"reason":"insufficientPermissions"}]}}""").list("t") })
        assertEquals(CloudDriveException.Kind.NETWORK, kindOf { status(403, """{"error":{"errors":[{"reason":"userRateLimitExceeded"}]}}""").list("t") })
        assertEquals(CloudDriveException.Kind.NETWORK, kindOf { status(429).list("t") })
        assertEquals(CloudDriveException.Kind.NETWORK, kindOf { status(503, "<html>").upload("t", "n", "x") })
        assertEquals(CloudDriveException.Kind.SERVER, kindOf { status(400).list("t") })
        assertEquals(CloudDriveException.Kind.SERVER, kindOf { client(Fake { ok("not json") }).list("t") })
    }

    @Test
    fun rfc3339Parsing() {
        assertEquals(1_798_727_025_123L, DriveAppDataClient.rfc3339Millis("2026-12-31T14:23:45.123Z"))
        assertEquals(1_798_727_025_000L, DriveAppDataClient.rfc3339Millis("2026-12-31T17:53:45+03:30"))
        assertEquals(null, DriveAppDataClient.rfc3339Millis("yesterday"))
    }
}
