package com.maymoney.app.data.cloud

/** N20: پاسخ HTTP (کد و بدنهٔ خام). */
class HttpResponse(val code: Int, val body: ByteArray) {
    fun text(): String = body.toString(Charsets.UTF_8)
}
