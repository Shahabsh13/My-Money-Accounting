package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.UpdateRelease
import com.maymoney.app.domain.usecase.update.UpdateRules
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/** N30: پاسخ GitHub `releases/latest` ⇒ [UpdateRelease] با قرارداد نام فایل [UpdateRules.ASSET_PATTERN]. */
object UpdateReleaseJsonMapper {
    private val json = Json { ignoreUnknownKeys = true }

    /** پاسخ `releases/latest` ⇒ نسخه، یا null (JSON خراب، پیش‌نویس/پیش‌انتشار، بی APK). */
    fun parse(raw: String?): UpdateRelease? {
        val o = runCatching { json.parseToJsonElement(raw.orEmpty()) as? JsonObject }.getOrNull() ?: return null
        fun text(obj: JsonObject, k: String) = (obj[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
        if ((o["draft"] as? JsonPrimitive)?.booleanOrNull == true || (o["prerelease"] as? JsonPrimitive)?.booleanOrNull == true) return null
        val tag = text(o, "tag_name")?.takeIf { it.isNotBlank() } ?: return null
        val assets = (o["assets"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
            .mapNotNull { a ->
                val name = text(a, "name") ?: return@mapNotNull null
                val url = text(a, "browser_download_url") ?: return@mapNotNull null
                if (!name.endsWith(".apk", ignoreCase = true) || !url.startsWith("https://")) return@mapNotNull null
                Triple(name, url, (a["size"] as? JsonPrimitive)?.longOrNull ?: 0L)
            }
        val conv = assets.firstOrNull { UpdateRules.ASSET_PATTERN.matches(it.first) }
        val asset = conv ?: assets.firstOrNull() ?: return null
        val m = conv?.let { UpdateRules.ASSET_PATTERN.find(it.first) }
        return UpdateRelease(
            tag = tag,
            versionName = m?.groupValues?.get(1) ?: UpdateRules.versionFromTag(tag),
            versionCode = m?.groupValues?.get(2)?.toIntOrNull(),
            notes = UpdateRules.cleanNotes(text(o, "body").orEmpty()),
            apkUrl = asset.second,
            apkName = asset.first,
            apkSize = asset.third,
        )
    }
}
