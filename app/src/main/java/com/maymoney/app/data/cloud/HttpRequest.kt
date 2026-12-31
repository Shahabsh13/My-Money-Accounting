package com.maymoney.app.data.cloud

/** N20: درخواست HTTP سادهٔ Drive REST (لایهٔ قابل جایگزینی برای آزمون با HTTP ساختگی). */
class HttpRequest(val method: String, val url: String, val headers: Map<String, String> = emptyMap(), val body: ByteArray? = null)
