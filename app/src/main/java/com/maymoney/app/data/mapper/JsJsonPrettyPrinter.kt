package com.maymoney.app.data.mapper

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.math.BigDecimal

/**
 * `JSON.stringify(value, null, 2)` جاوااسکریپت برای مقدار JSON خوانده‌شده: تورفتگی دو فاصله، `": "` پس از کلید، آرایه/شیء خالی `[]`/`{}`،
 * گریز رشته مثل JS (`\"`، `\\`، `\b\f\n\r\t`، دیگر نویسه‌های کنترلی و جانشین تنها `\uXXXX` کوچک) و عدد به شکل `Number#toString`.
 */
object JsJsonPrettyPrinter {
    fun print(value: JsonElement): String = StringBuilder().also { write(it, value, "") }.toString()

    /** `JSON.stringify(value)` فشرده (بی فاصله) با همان گریز رشته و قالب عدد. */
    fun compact(value: JsonElement): String = StringBuilder().also { writeCompact(it, value) }.toString()

    private fun writeCompact(sb: StringBuilder, v: JsonElement) {
        when (v) {
            is JsonNull -> sb.append("null")
            is JsonPrimitive -> if (v.isString) string(sb, v.content) else sb.append(primitive(v.content))
            is JsonArray -> {
                sb.append('[')
                v.forEachIndexed { i, e -> if (i > 0) sb.append(','); writeCompact(sb, e) }
                sb.append(']')
            }
            is JsonObject -> {
                sb.append('{')
                var i = 0
                for ((k, e) in v) {
                    if (i++ > 0) sb.append(',')
                    string(sb, k)
                    sb.append(':')
                    writeCompact(sb, e)
                }
                sb.append('}')
            }
        }
    }

    private fun write(sb: StringBuilder, v: JsonElement, indent: String) {
        when (v) {
            is JsonNull -> sb.append("null")
            is JsonPrimitive -> if (v.isString) string(sb, v.content) else sb.append(primitive(v.content))
            is JsonArray -> if (v.isEmpty()) sb.append("[]") else {
                val inner = "$indent  "
                sb.append("[\n")
                v.forEachIndexed { i, e ->
                    sb.append(inner)
                    write(sb, e, inner)
                    if (i < v.size - 1) sb.append(',')
                    sb.append('\n')
                }
                sb.append(indent).append(']')
            }
            is JsonObject -> if (v.isEmpty()) sb.append("{}") else {
                val inner = "$indent  "
                sb.append("{\n")
                var i = 0
                for ((k, e) in v) {
                    sb.append(inner)
                    string(sb, k)
                    sb.append(": ")
                    write(sb, e, inner)
                    if (i++ < v.size - 1) sb.append(',')
                    sb.append('\n')
                }
                sb.append(indent).append('}')
            }
        }
    }

    private fun primitive(content: String): String {
        if (content == "true" || content == "false") return content
        val d = content.toDoubleOrNull() ?: return content
        if (d.isNaN() || d.isInfinite()) return "null"
        if (d == Math.rint(d) && kotlin.math.abs(d) < 1e21) return BigDecimal(d).toPlainString().let { if (it == "-0") "0" else it }
        return d.toString().replace("E", "e").let { if ("e" in it && "e-" !in it) it.replace("e", "e+") else it }
    }

    fun string(sb: StringBuilder, s: String) {
        sb.append('"')
        for (i in s.indices) {
            val c = s[i]
            when {
                c == '"' -> sb.append("\\\"")
                c == '\\' -> sb.append("\\\\")
                c == '\b' -> sb.append("\\b")
                c == '\u000c' -> sb.append("\\f")
                c == '\n' -> sb.append("\\n")
                c == '\r' -> sb.append("\\r")
                c == '\t' -> sb.append("\\t")
                c.code < 0x20 -> sb.append("\\u").append(c.code.toString(16).padStart(4, '0'))
                c.isHighSurrogate() && !(i + 1 < s.length && s[i + 1].isLowSurrogate()) -> sb.append("\\u").append(c.code.toString(16))
                c.isLowSurrogate() && !(i > 0 && s[i - 1].isHighSurrogate()) -> sb.append("\\u").append(c.code.toString(16))
                else -> sb.append(c)
            }
        }
        sb.append('"')
    }
}
