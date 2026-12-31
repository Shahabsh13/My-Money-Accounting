package com.maymoney.app.data.cloud

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * N20: HTTP با `HttpURLConnection` خود اندروید (بی کتابخانهٔ سنگین google-api-client و بی OkHttp). مهلت‌های کوتاه تا قطع VPN/اینترنت زود
 * به خطای نرم شبکه برسد.
 */
class UrlConnectionTransport(private val connectTimeoutMs: Int = 15_000, private val readTimeoutMs: Int = 45_000) : HttpTransport {
    override fun execute(request: HttpRequest): HttpResponse {
        val connection = URL(request.url).openConnection() as? HttpURLConnection ?: throw IOException("not an http url")
        try {
            connection.requestMethod = request.method
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeoutMs
            connection.useCaches = false
            request.headers.forEach { (k, v) -> connection.setRequestProperty(k, v) }
            val body = request.body
            if (body != null) {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }
            }
            val code = connection.responseCode
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
            return HttpResponse(code, bytes)
        } finally {
            connection.disconnect()
        }
    }
}
