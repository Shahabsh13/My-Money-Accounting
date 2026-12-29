package com.maymoney.app.domain.model

/** یک قلم `.meta-box` گزارش HTML: «[key]:» پررنگ و [value] با رنگ ARGB اختیاری (`<span style="color: …">` درون قلم). */
data class ExportedHtmlMeta(val key: String, val value: String, val color: Long? = null)
