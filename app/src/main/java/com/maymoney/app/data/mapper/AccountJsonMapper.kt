package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.Account
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت بی‌اتلاف شیء JSON نسخهٔ WebView (`hesabno:accounts_v5 / hesabno:accounts`) ⇄ [Account].
 * `toJson(fromJson(o))` از نظر محتوا برابر `o` است؛ هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object AccountJsonMapper {
    /** منبع اصلی حساب‌ها در نسخهٔ WebView. */
    const val DEFAULT_SOURCE_KEY = "hesabno:accounts_v5"

    /** خواندن یک قلم از آرایهٔ JS. */
    fun fromJson(o: JsonObject, position: Int, sourceKey: String = DEFAULT_SOURCE_KEY): Account {
        val r = JsObjectReader(o)
        return Account(
            sourceKey = sourceKey,
            position = position,
            id = r.key("id"),
            group = r.string("group"),
            code = r.string("code"),
            name = r.string("name"),
            picture = r.string("picture"),
            parentId = r.key("parentId"),
            active = r.bool("active"),
            pinned = r.bool("pinned"),
            system = r.bool("system"),
            locked = r.bool("locked"),
            initialBalance = r.long("initialBalance"),
            nature = r.string("nature"),
            extraJson = r.remainingJson(),
        )
    }

    /** بازسازی شیء JSON همان‌طور که JS ذخیره می‌کند. */
    fun toJson(item: Account): JsonObject = JsObjectWriter()
        .key("id", item.id)
        .string("group", item.group)
        .string("code", item.code)
        .string("name", item.name)
        .string("picture", item.picture)
        .key("parentId", item.parentId)
        .bool("active", item.active)
        .bool("pinned", item.pinned)
        .bool("system", item.system)
        .bool("locked", item.locked)
        .long("initialBalance", item.initialBalance)
        .string("nature", item.nature)
        .extra(item.extraJson)
        .build()
}
