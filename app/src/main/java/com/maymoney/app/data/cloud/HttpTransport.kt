package com.maymoney.app.data.cloud

/** N20: لایهٔ HTTP؛ خطای شبکه = [java.io.IOException]. برنامه [UrlConnectionTransport] را به کار می‌برد، آزمون‌ها لایهٔ ساختگی. */
fun interface HttpTransport {
    @Throws(java.io.IOException::class)
    fun execute(request: HttpRequest): HttpResponse
}
