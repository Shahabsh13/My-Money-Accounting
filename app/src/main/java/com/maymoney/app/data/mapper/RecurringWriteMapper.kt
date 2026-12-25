package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.Shortcut
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * ادغام رکوردهای فرم «دوره‌ای و میانبرهای سریع» (فاز C، C-7) با قلم موجود از راه همان شیء JSON نسخهٔ WebView
 * ([RecurringRuleJsonMapper]/[ShortcutJsonMapper])، تا کلیدهای ستون‌دار و `extraJson` یکدست بمانند:
 * - ویرایش قاعده: کلیدهای فرم `Eq` از رکورد تازه (null ⇒ بی‌کلید)، کلیدهای «برداشته از قاعدهٔ قبلی» اگر رکورد تازه مقدار ستونی
 *   ندارد همان مقدار خام قبلی، و بقیهٔ کلیدها (`project`، ناشناخته‌ها؛ B104) از قلم قبلی؛
 * - ویرایش میانبر (`{...l, …}`): کلیدهای فرم `S` از رکورد تازه و بقیه از قلم قبلی؛
 * - به‌روزرسانی (`{...C, …}`): ستون‌های تازه بر `extraJson` قبلی می‌چربند.
 */
object RecurringWriteMapper {
    /** کلیدهای فرم «ذخیره میانبر». */
    val SHORTCUT_FORM_KEYS: Set<String> = setOf("name", "type", "amount", "from", "to", "description")

    fun editRule(form: RecurringRule, current: RecurringRule, formKeys: Collection<String>, carried: Set<String>, position: Int): RecurringRule {
        val out = LinkedHashMap<String, JsonElement>(RecurringRuleJsonMapper.toJson(form.copy(extraJson = null)))
        for ((key, value) in RecurringRuleJsonMapper.toJson(current)) {
            if (key in out) continue
            if (key !in formKeys || key in carried) out[key] = value
        }
        return RecurringRuleJsonMapper.fromJson(JsonObject(out), position)
    }

    fun updateRule(rule: RecurringRule, position: Int): RecurringRule =
        RecurringRuleJsonMapper.fromJson(RecurringRuleJsonMapper.toJson(rule), position)

    fun newRule(rule: RecurringRule, position: Int): RecurringRule =
        RecurringRuleJsonMapper.fromJson(RecurringRuleJsonMapper.toJson(rule.copy(extraJson = null)), position)

    fun editShortcut(form: Shortcut, current: Shortcut, position: Int): Shortcut {
        val out = LinkedHashMap<String, JsonElement>(ShortcutJsonMapper.toJson(form.copy(id = null, enabled = null, project = null, familyMember = null, extraJson = null)))
        for ((key, value) in ShortcutJsonMapper.toJson(current)) {
            if (key in out || key in SHORTCUT_FORM_KEYS) continue
            out[key] = value
        }
        return ShortcutJsonMapper.fromJson(JsonObject(out), position)
    }

    fun newShortcut(shortcut: Shortcut, position: Int): Shortcut =
        ShortcutJsonMapper.fromJson(ShortcutJsonMapper.toJson(shortcut.copy(extraJson = null)), position)

    /** `enabled: !enabled` با درستی JS مقدار قبلی (ستون یا `extraJson`). */
    fun toggleShortcut(current: Shortcut, position: Int): Shortcut {
        val json = ShortcutJsonMapper.toJson(current)
        val out = LinkedHashMap<String, JsonElement>(json)
        out["enabled"] = JsonPrimitive(!truthy(json["enabled"]))
        return ShortcutJsonMapper.fromJson(JsonObject(out), position)
    }

    /** B106: مبلغ عددی میانبر قدیمی (در `extraJson`) به رشتهٔ ارقام برای فرم ویرایش. */
    fun shortcutForForm(current: Shortcut): Shortcut {
        if (current.amount != null) return current
        val raw = ShortcutJsonMapper.toJson(current)["amount"] as? JsonPrimitive ?: return current
        if (raw is JsonNull || raw.isString || raw.booleanOrNull != null) return current
        val n = raw.doubleOrNull ?: return current
        val text = if (n == Math.floor(n) && Math.abs(n) < 1e18) n.toLong().toString() else raw.content
        return current.copy(amount = text)
    }

    private fun truthy(e: JsonElement?): Boolean = when (e) {
        null, is JsonNull -> false
        is JsonPrimitive -> when {
            e.isString -> e.content.isNotEmpty()
            e.booleanOrNull != null -> e.booleanOrNull == true
            else -> e.doubleOrNull?.let { it != 0.0 && !it.isNaN() } ?: true
        }
        else -> true
    }
}
