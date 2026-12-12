package com.maymoney.app.settings

import com.maymoney.app.data.mapper.StoredPermissionsMapper
import com.maymoney.app.domain.model.PermissionBarTone
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.usecase.settings.GetPermissionsPageUseCase
import com.maymoney.app.domain.usecase.settings.PermissionsPageRules
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قواعد صفحهٔ «مدیریت دسترسی‌ها» (بند ۵-۱، `oq`/`ub`/`B4`) در برابر مرجع WebView با `HnBridge` تزریق‌شده (حالت اندروید) در
 * چهارده سناریو: بی‌مجوز، همه‌مجوز، همه‌فعال (۱۰۰٪)، خاموش‌کردن‌های کاربر و `hesabno:sms = "false"`، اولویت
 * `hesabno:biometric`، `clipboard: false`، JSON نامعتبر/`null`/آرایه/عدد، پرچم‌های غیربولی، `sms: false`، حافظهٔ اندروید
 * قدیمی بی‌مجوز و ۴ از ۷. هیچ انحرافی از مرجع نیست؛ سناریوی `browserDefaults` (بی‌پل، Chromium) فقط سند است چون Native همیشه
 * اندروید است.
 */
class PermissionsPageRulesTest {
    private fun JsonObject.s(key: String) = this[key]!!.jsonPrimitive.content

    private fun nativeView(name: String) = runBlocking {
        val (repo, dao) = SettingsTestData.repository(SettingsTestData.permissionValues(name))
        val device = SettingsTestData.Device(SettingsTestData.bridge(name)!!)
        val view = GetPermissionsPageUseCase(repo, device)()
        assertEquals(0, dao.writes)
        assertEquals(1, device.reads)
        assertEquals(listOf("hesabno:permissions", "hesabno:sms", "hesabno:biometric"), dao.requested)
        view
    }

    private fun tone(barClass: String) = when (barClass) {
        "from-emerald-500 to-teal-400" -> PermissionBarTone.EMERALD
        "from-cyan-500 to-sky-400" -> PermissionBarTone.CYAN
        "from-amber-500 to-orange-400" -> PermissionBarTone.AMBER
        else -> error(barClass)
    }

    private fun check(name: String) {
        val ref = SettingsTestData.permissions(name)
        val v = nativeView(name)
        assertEquals(ref.s("title"), v.title)
        assertEquals(ref.s("summaryLabel"), v.summaryLabel)
        assertEquals(name, ref.s("count"), v.countText)
        assertEquals(ref.s("percent"), v.percentText)
        assertEquals("${v.percent}%", ref.s("barWidth"))
        assertEquals(tone(ref.s("barClass")), v.barTone)
        assertEquals(ref.s("privacy"), v.privacyLabel + v.privacyText)
        assertEquals(listOf(PermissionsPageRules.RESET, PermissionsPageRules.GRANT_ALL, PermissionsPageRules.CONFIRM), ref["buttons"]!!.jsonArray.map { it.jsonPrimitive.content })
        val cards = ref["cards"]!!.jsonArray.map { it.jsonObject }
        assertEquals(PermissionKey.values().map { it.key }, cards.map { it.s("key") })
        cards.forEachIndexed { i, c ->
            val card = v.cards[i]
            assertEquals(c.s("key"), card.key.key)
            assertEquals(c.s("title"), card.title)
            assertEquals(c.s("subtitle"), card.subtitle)
            assertEquals("$name ${c.s("key")}", c.s("statusAttr") == "granted", card.granted)
            assertEquals(c.s("checked") == "true", card.granted)
            assertEquals(c.s("status"), if (card.granted) PermissionsPageRules.GRANTED else PermissionsPageRules.DENIED)
            assertEquals(c["critical"]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content, card.criticalBadge)
            assertEquals(if (card.granted) "1" else "0.8", c.s("dimmed"))
        }
        // WebView با باز کردن صفحه چیزی نمی‌نویسد (مقدارهای ذخیره‌شده همان بذرند)؛ Native هم (dao.writes = 0).
        val stored = ref["stored"]!!.jsonObject
        val seed = SettingsTestData.permissionValues(name)
        assertEquals(seed["hesabno:permissions"], stored["permissions"]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content)
        assertEquals(seed["hesabno:sms"], stored["sms"]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content)
        assertEquals(seed["hesabno:biometric"], stored["biometric"]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content)
    }

    @Test fun androidScenariosMatchWebView() {
        val names = SettingsTestData.permissionNames - "browserDefaults"
        assertEquals(14, names.size)
        for (name in names) check(name)
    }

    @Test fun thresholdsOfTheSummaryBar() {
        assertEquals("٪۱۰۰", SettingsTestData.permissions("allGranted").s("percent"))
        assertEquals(PermissionBarTone.EMERALD, PermissionsPageRules.tone(100))
        assertEquals(PermissionBarTone.CYAN, PermissionsPageRules.tone(71))
        assertEquals(PermissionBarTone.CYAN, PermissionsPageRules.tone(60))
        assertEquals(PermissionBarTone.AMBER, PermissionsPageRules.tone(57))
        assertEquals(29, PermissionsPageRules.percent(2, 7))
        assertEquals(14, PermissionsPageRules.percent(1, 7))
        assertEquals(43, PermissionsPageRules.percent(3, 7))
    }

    @Test fun detailsTextsMatchWebView() {
        val details = SettingsTestData.permissions("bridgeAll")["details"]!!.jsonArray.map { it.jsonObject }
        val cards = nativeView("bridgeAll").cards
        assertEquals(7, details.size)
        details.forEachIndexed { i, d ->
            assertEquals(cards[i].key.key, d.s("key"))
            assertEquals(PermissionsPageRules.WHY_LABEL, d.s("whyLabel"))
            assertEquals(PermissionsPageRules.PRIVACY_NOTE_LABEL, d.s("privacyLabel"))
            assertEquals(cards[i].whyNeeded, d.s("why"))
            assertEquals(cards[i].privacyNote, d.s("privacy"))
            assertEquals("1", d.s("open")) // فقط یک جعبه باز (آکاردئون)
        }
        assertEquals("0", SettingsTestData.permissions("bridgeAll").s("detailsAfterCollapse"))
    }

    @Test fun browserScenarioIsOnlyDocumentation() {
        // Chromium بی‌پل: حافظه و شبکه مجاز (۲ از ۷). Native همیشه اندروید است و این مسیر را ندارد.
        val ref = SettingsTestData.permissions("browserDefaults")
        assertEquals("(۲ از ۷ فعال)", ref.s("count"))
        assertNull(SettingsTestData.bridge("browserDefaults"))
    }

    @Test fun mapperKeepsOnlyBooleanProperties() {
        assertEquals(emptyMap<String, Boolean>(), StoredPermissionsMapper.flags(null))
        assertEquals(emptyMap<String, Boolean>(), StoredPermissionsMapper.flags("{bad"))
        assertEquals(emptyMap<String, Boolean>(), StoredPermissionsMapper.flags("null"))
        assertEquals(emptyMap<String, Boolean>(), StoredPermissionsMapper.flags("[true,false]"))
        assertEquals(emptyMap<String, Boolean>(), StoredPermissionsMapper.flags("5"))
        assertEquals(emptyMap<String, Boolean>(), StoredPermissionsMapper.flags("\"x\""))
        assertEquals(
            mapOf("sms" to false, "clipboardGranted" to true),
            StoredPermissionsMapper.flags("""{"storage":"false","notifications":0,"sms":false,"clipboardGranted":true,"biometrics":"true","x":null,"y":{}}"""),
        )
        assertTrue(PermissionsPageRules.view(com.maymoney.app.domain.model.PermissionsPageSource(
            com.maymoney.app.domain.model.StoredPermissions(), com.maymoney.app.domain.model.DevicePermissionState(true, true, true, true),
        )).cards.first { it.key == PermissionKey.NETWORK }.granted)
        assertFalse(PermissionsPageRules.granted(com.maymoney.app.domain.model.PermissionsPageSource(
            com.maymoney.app.domain.model.StoredPermissions(), com.maymoney.app.domain.model.DevicePermissionState(true, true, true, true), online = false,
        )).getValue(PermissionKey.NETWORK))
    }
}
