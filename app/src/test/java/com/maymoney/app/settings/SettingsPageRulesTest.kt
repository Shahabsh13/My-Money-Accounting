package com.maymoney.app.settings

import com.maymoney.app.domain.model.SettingsRowKind
import com.maymoney.app.domain.usecase.settings.GetSettingsPageUseCase
import com.maymoney.app.domain.usecase.settings.SettingsPageRules
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قواعد صفحهٔ «تنظیمات پایه» (بند ۵-۱) در برابر مرجع WebView (`Rq`/`Ql`، Chromium ۳۹۳×۸۷۳) در یازده سناریو: پیش‌فرض‌ها،
 * قفل + یادآوری خاموش + ۷ روز + اسلش، کلید قدیمی `number_format`، کاما انگلیسی با «-۲ روز» و تومان، قالب نامعتبر، روز با
 * فاصله، روز اعشاری، و چهار حالت قفل (PIN نامعتبر/بی‌PIN هنگام شروع، `TRUE`، و PIN نامعتبر پس از شروع).
 * دو انحراف عمدی: «اصلاح ۱» (قفل بی‌PIN معتبر «غیرفعال») و «تصمیم صاحب پروژه» (ردیف ارقام بی‌ریال/تومان)؛ رفتار WebView همان‌جا
 * با `webViewLockBadge`/`webViewCurrencyFormatRow` assert می‌شود (سند).
 */
class SettingsPageRulesTest {
    private fun JsonObject.s(key: String) = this[key]!!.jsonPrimitive.content
    private fun rows(name: String) = SettingsTestData.settings(name)["rows"]!!.jsonArray.map { it.jsonObject }

    private fun nativeView(name: String) = runBlocking {
        val (repo, dao) = SettingsTestData.repository(SettingsTestData.settingsValues(name))
        val view = GetSettingsPageUseCase(repo)()
        assertEquals(0, dao.writes)
        assertFalse("hesabno:currency must never be read", "hesabno:currency" in dao.requested)
        view
    }

    private fun check(name: String, lockFix: Boolean = false) {
        val ref = rows(name)
        val values = SettingsTestData.settingsValues(name)
        val v = nativeView(name)
        assertEquals(SettingsTestData.settings(name).s("title"), v.title)
        assertEquals(SettingsRowKind.values().map { it.webId }, ref.map { it.s("id") })
        // B154 (تفاوت عمدی): Native سه ردیف دارد؛ ردیف چهارم WebView («واحد پول و جداسازی ارقام») حذف شد.
        assertEquals(listOf(SettingsRowKind.HOME_WIDGETS, SettingsRowKind.SECURITY, SettingsRowKind.NOTIFICATIONS), v.rows.map { it.kind })
        assertEquals(4, ref.size)
        for (i in 0..2) {
            assertEquals("$name ${ref[i].s("id")}", ref[i].s("title"), v.rows[i].title)
            assertEquals(ref[i].s("subtitle"), v.rows[i].subtitle)
            if (i == 1 && lockFix) {
                // اصلاح ۱: WebView «فعال» (فقط `lock === "true"`)؛ Native «غیرفعال» چون PIN معتبر نیست (دروازهٔ شروع).
                assertEquals(SettingsPageRules.webViewLockBadge(values["hesabno:lock"]), ref[i].s("badge"))
                assertEquals(SettingsPageRules.ACTIVE, ref[i].s("badge"))
                assertEquals(SettingsPageRules.INACTIVE, v.rows[i].badge)
            } else {
                assertEquals("$name ${ref[i].s("id")}", ref[i].s("badge"), v.rows[i].badge)
            }
        }
        // تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۱): ردیف چهارم WebView «واحد پول و جداسازی ارقام» با ریال/تومان است (سند)…
        val format = SettingsPageRules.numberFormat(values["hesabno:numFormat"], values["hesabno:number_format"])
        val webView = SettingsPageRules.webViewCurrencyFormatRow(values["hesabno:currency"], format)
        assertEquals(ref[3].s("title"), webView.title)
        assertEquals(ref[3].s("subtitle"), webView.subtitle)
        assertEquals(ref[3].s("badge"), webView.badge)
        // …ردیف C-8 Native (تصمیم ۳) فقط قالب ارقام را نشان می‌داد (بی‌هیچ ریال/تومان یا «واحد پول»)؛ از B154 دیگر در صفحه ساخته
        // نمی‌شود و [SettingsPageRules.numberFormatRow] فقط سند است.
        val row = SettingsPageRules.numberFormatRow(format)
        assertFalse(v.rows.any { it.kind == SettingsRowKind.NUMBER_FORMAT })
        assertEquals(SettingsPageRules.NUMBER_FORMAT_TITLE, row.title)
        assertEquals(SettingsPageRules.NUMBER_FORMAT_SUBTITLE, row.subtitle)
        assertEquals(ref[3].s("badge").substringAfter(" · "), row.badge)
        for (text in listOf(row.title, row.subtitle, row.badge)) {
            assertFalse(text, text.contains("ریال") || text.contains("تومان") || text.contains("واحد پول"))
        }
    }

    @Test fun defaultsMatchWebView() = check("defaults")

    @Test fun lockReminderOffSevenDaysAndSlash() = check("values")

    @Test fun legacyNumberFormatKeyAndCustomTime() = check("legacyFormat")

    @Test fun standardFormatNegativeDaysAndTomanIsHidden() {
        check("standardToman")
        // WebView با `hesabno:currency = toman` «تومان · …» نشان می‌دهد؛ Native همان نشان قالب ارقام را بی‌واحد پول.
        assertEquals("تومان · کاما انگلیسی", rows("standardToman")[3].s("badge"))
        assertEquals("کاما انگلیسی", SettingsPageRules.numberFormatRow(SettingsPageRules.numberFormat("standard", null)).badge)
        assertEquals(3, nativeView("standardToman").rows.size) // B154
    }

    @Test fun invalidFormatFallsBackToPersianComma() = check("invalidFormat")

    @Test fun spacedAndDecimalDaysFollowJsNumber() {
        check("spacedDays")
        check("decimalDays")
    }

    @Test fun lockNeedsAFourDigitPinLikeTheStartupGate() {
        // WebView هنگام شروع قفل بی‌PIN معتبر را خاموش می‌کند (`lockAfterStartup = "false"`)؛ Native همان قاعده را فقط در خواندن.
        for (name in listOf("lockInvalidPin", "lockNoPin")) {
            assertEquals("false", SettingsTestData.settings(name).s("lockAfterStartup"))
            check(name)
        }
        check("lockUpper")
        check("lockPostInvalidPin", lockFix = true)
        assertEquals("true", SettingsTestData.settings("lockPostInvalidPin").s("lockAfterStartup"))
    }

    @Test fun everyReferenceScenarioIsChecked() {
        assertEquals(
            setOf("defaults", "values", "legacyFormat", "standardToman", "invalidFormat", "spacedDays", "decimalDays", "lockInvalidPin", "lockNoPin", "lockUpper", "lockPostInvalidPin"),
            SettingsTestData.settingsNames,
        )
        for (name in SettingsTestData.settingsNames) assertTrue(SettingsTestData.settings(name)["seed"] !is JsonNull)
    }

    @Test fun ruleEdgeCases() {
        assertEquals(3.0, SettingsPageRules.checkAlertDays(null), 0.0)
        assertEquals(3.0, SettingsPageRules.checkAlertDays(""), 0.0)
        assertEquals(3.0, SettingsPageRules.checkAlertDays("-0"), 0.0)
        assertEquals(3.0, SettingsPageRules.checkAlertDays("۵"), 0.0) // JS: Number("۵") = NaN
        assertEquals(16.0, SettingsPageRules.checkAlertDays("0x10"), 0.0)
        assertEquals("Infinity", SettingsPageRules.jsNumberText(SettingsPageRules.checkAlertDays("Infinity")))
        assertEquals("2.5", SettingsPageRules.jsNumberText(2.5))
        assertEquals("-2", SettingsPageRules.jsNumberText(-2.0))
        assertEquals("21:00", SettingsPageRules.reminderTime(""))
        assertTrue(SettingsPageRules.reminderOn("FALSE"))
        assertFalse(SettingsPageRules.lockEnabled("true", "۱۲۳۴"))
        assertFalse(SettingsPageRules.lockEnabled("true", "12345"))
        assertTrue(SettingsPageRules.lockEnabled("true", "0000"))
        assertEquals("comma", SettingsPageRules.numberFormat(null, null))
        assertEquals("space", SettingsPageRules.numberFormat(null, "space"))
    }
}
