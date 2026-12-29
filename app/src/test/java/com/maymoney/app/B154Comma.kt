package com.maymoney.app

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * B154 (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۷:۱۴): Native همه‌جا جداکنندهٔ هزارگان استاندارد «,» را می‌کشد. متن مرجع WebView (fixtureهای
 * JS با «،» پیش‌فرض `uk` یا «٬» `toLocaleString("fa-IR")`) در آزمون‌های تفاضلی با [of] به همان متن با «,» برده می‌شود؛ هر جای دیگر
 * متن باید عیناً برابر بماند (تفاوت عمدی فقط جداکننده است).
 */
object B154Comma {
    private val separator = Regex("(?<=[۰-۹0-9])[،٬](?=[۰-۹0-9]{3})")

    /** متن WebView با «,» به‌جای «،»/«٬» میان ارقام. */
    fun of(text: String): String = separator.replace(text, ",")

    /** همان [of] برای فهرست. */
    fun of(texts: List<String>): List<String> = texts.map(::of)

    /** همهٔ رشته‌های یک fixture JSON مرجع WebView با [of] (کلیدها دست‌نخورده). */
    fun json(element: JsonElement): JsonElement = when (element) {
        is JsonObject -> JsonObject(element.mapValues { json(it.value) })
        is JsonArray -> JsonArray(element.map { json(it) })
        is JsonPrimitive -> if (element.isString) JsonPrimitive(of(element.content)) else element
        else -> element
    }
}
