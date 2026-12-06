package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.Shortcut
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت بی‌اتلاف شیء JSON نسخهٔ WebView (`hesabno:shortcuts`) ⇄ [Shortcut].
 * `toJson(fromJson(o))` از نظر محتوا برابر `o` است؛ هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object ShortcutJsonMapper {
    /** خواندن یک قلم از آرایهٔ JS. */
    fun fromJson(o: JsonObject, position: Int): Shortcut {
        val r = JsObjectReader(o)
        return Shortcut(
            position = position,
            id = r.key("id"),
            name = r.string("name"),
            type = r.string("type"),
            amount = r.string("amount"),
            fromAccount = r.string("from"),
            toAccount = r.string("to"),
            project = r.string("project"),
            familyMember = r.string("familyMember"),
            description = r.string("description"),
            enabled = r.bool("enabled"),
            extraJson = r.remainingJson(),
        )
    }

    /** بازسازی شیء JSON همان‌طور که JS ذخیره می‌کند. */
    fun toJson(item: Shortcut): JsonObject = JsObjectWriter()
        .key("id", item.id)
        .string("name", item.name)
        .string("type", item.type)
        .string("amount", item.amount)
        .string("from", item.fromAccount)
        .string("to", item.toAccount)
        .string("project", item.project)
        .string("familyMember", item.familyMember)
        .string("description", item.description)
        .bool("enabled", item.enabled)
        .extra(item.extraJson)
        .build()
}
