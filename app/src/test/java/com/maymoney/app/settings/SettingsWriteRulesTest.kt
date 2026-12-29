package com.maymoney.app.settings

import com.maymoney.app.data.mapper.SecurityPermissionsMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.PinConfirmTone
import com.maymoney.app.domain.model.SecurityDraft
import com.maymoney.app.domain.usecase.settings.NotificationSettingsRules
import com.maymoney.app.domain.usecase.settings.NumberFormatRules
import com.maymoney.app.domain.usecase.settings.SecuritySettingsRules
import com.maymoney.app.domain.usecase.settings.SettingsPageRules
import com.maymoney.app.ui.feature.settings.SettingsAction
import com.maymoney.app.ui.feature.settings.SettingsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.boolean
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * آزمون تفاضلی پنجره‌های نوشتنی «تنظیمات پایه» (فاز C، C-8) در برابر **کد واقعی 067/076**: `tools/js/native-settings-write-fixtures.cjs`
 * بازهٔ `Fq…Rq` اسکریپت 067 را بی‌تغییر با رندرکنندهٔ کوچک اجرا می‌کند و پس از هر گام نمای پنجره، نشان ردیف‌ها، پیام‌های کوتاه و
 * کلیدهای ذخیره را ثبت می‌کند (`app/src/test/resources/settings/js-settings-write-fixtures.json`). این آزمون همان گام‌ها را روی
 * ViewModel، `EditSettingsUseCase` و [com.maymoney.app.data.repository.SettingsWriteRepositoryImpl] واقعی روی `stored_values`
 * درون‌حافظه ([SettingsWriteTestStore]) اجرا می‌کند و همه را برابر می‌خواهد. تفاوت‌های ثبت‌شده: نشان ردیف قفل از ذخیره (اصلاح ۱ بند
 * ۵ + B114)، ردیف/پیام «جداسازی ارقام» بی «ریال»/«واحد پول» (تصمیم ۳)، و اصلاح‌های B114…B118 که هر کدام جدا سنجیده می‌شوند.
 * زمان‌بندی اعلان اندروید (`HnBridge`) در C-8 وصل نیست؛ Native هیچ فراخوانی ندارد (fixture ثبتشان می‌کند).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsWriteRulesTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/settings/js-settings-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    private val keys = listOf(
        "hesabno:lock", "hesabno:pin", "hesabno:biometric", "hesabno:permissions", "hesabno:reminder", "hesabno:reminderTime",
        "hesabno:checkAlertDays", "hesabno:numFormat", "hesabno:number_format",
    )

    private fun group(name: String) = fixture[name]!!.jsonArray.map { it.jsonObject }

    private fun scenario(group: String, name: String) = group(group).first { it["name"]!!.jsonPrimitive.content == name }

    private fun seed(s: JsonObject): Map<String, String> = s["seed"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }

    private class Run(val store: SettingsWriteTestStore) {
        val toasts = mutableListOf<String>()
        val state: SettingsUiState get() = store.vm.state.value

        fun takeToasts(): List<String> {
            store.vm.state.value.toast?.let { toasts += it.text; store.vm.consumeToast() }
            return toasts.toList().also { toasts.clear() }
        }
    }

    private fun run(s: JsonObject) = Run(SettingsWriteTestStore(seed(s)))

    private fun step(r: Run, name: String, arg: JsonElement?) {
        val vm = r.store.vm
        val text = (arg as? JsonPrimitive)?.takeIf { it.isString }?.content
        when (name) {
            "openSecurity" -> vm.onAction(SettingsAction.SECURITY)
            "openNotifications" -> vm.onAction(SettingsAction.NOTIFICATIONS)
            "openNumberFormat" -> vm.onAction(SettingsAction.NUMBER_FORMAT)
            "lock" -> vm.securityLock(arg!!.jsonPrimitive.boolean)
            "pin" -> vm.securityPin(text!!)
            "confirm" -> vm.securityConfirm(text!!)
            "pinEye" -> vm.securityPinEye()
            "confirmEye" -> vm.securityConfirmEye()
            "biometric" -> vm.securityBiometric(arg!!.jsonPrimitive.boolean)
            "saveSecurity" -> vm.securitySave()
            "closeSecurity", "closeDialog", "cancelNumberFormat" -> vm.closeDialog()
            "reminder" -> vm.reminder(arg!!.jsonPrimitive.boolean)
            "time" -> text!!.split(":").let { vm.reminderTime(it[0].toInt(), it[1].toInt()) }
            "saveNotifications" -> vm.saveNotifications()
            "checksTab" -> vm.notificationsTab(true)
            "dailyTab" -> vm.notificationsTab(false)
            "pickDays" -> vm.pickDays(arg!!.jsonPrimitive.int.toString())
            "confirmDays" -> vm.confirmDays()
            "pickFormat" -> vm.pickNumberFormat(NumberFormatRules.OPTIONS.first { it.label == text }.id)
            "saveNumberFormat" -> vm.saveNumberFormat()
            else -> error("unknown step $name")
        }
    }

    /** نمای پنجرهٔ Native به شکل `dialog()` مولد. */
    private fun dialog(st: SettingsUiState): JsonElement {
        st.security?.let { u ->
            val m = linkedMapOf<String, JsonElement>("kind" to JsonPrimitive("security"), "lock" to JsonPrimitive(u.lock))
            if (u.lock) {
                m["pin"] = JsonPrimitive(u.pin)
                m["pinVisible"] = JsonPrimitive(u.pinVisible)
                m["confirm"] = JsonPrimitive(u.confirm)
                m["confirmVisible"] = JsonPrimitive(u.confirmVisible)
                m["biometric"] = JsonPrimitive(u.biometric)
                m["biometricDisabled"] = JsonPrimitive(!u.biometricEnabled)
                m["biometricSubtitle"] = JsonPrimitive(u.biometricSubtitle)
                m["message"] = u.message?.let { msg ->
                    JsonObject(
                        mapOf(
                            "text" to JsonPrimitive(msg.text),
                            "role" to JsonPrimitive(if (msg.alert) "alert" else "status"),
                            "tone" to JsonPrimitive(
                                when (msg.tone) {
                                    PinConfirmTone.AMBER -> "amber"
                                    PinConfirmTone.EMERALD -> "emerald"
                                    PinConfirmTone.ROSE -> "rose"
                                },
                            ),
                        ),
                    )
                } ?: JsonNull
            }
            val invalid = listOfNotNull(
                if (u.pinInvalid) "hesabno-security-pin-input" else null,
                if (u.confirmInvalid) "hesabno-security-pin-confirm-input" else null,
            ).sorted()
            m["invalid"] = JsonArray(invalid.map { JsonPrimitive(it) })
            return JsonObject(m)
        }
        st.notifications?.let { u ->
            val m = linkedMapOf<String, JsonElement>(
                "kind" to JsonPrimitive("notifications"),
                "tab" to JsonPrimitive(if (u.checksTab) "checks" else "daily"),
                "reminder" to JsonPrimitive(u.reminderOn),
                "time" to if (u.reminderOn) JsonPrimitive(u.time) else JsonNull,
            )
            if (u.checksTab) m["selected"] = JsonPrimitive(u.choices.first { it.selected }.value)
            return JsonObject(m)
        }
        st.numberFormat?.let { u ->
            return JsonObject(
                mapOf(
                    "kind" to JsonPrimitive("numberFormat"),
                    "preview" to JsonPrimitive(u.preview),
                    "options" to JsonArray(
                        u.choices.map {
                            JsonObject(mapOf("label" to JsonPrimitive(it.label), "sample" to JsonPrimitive(it.sample), "selected" to JsonPrimitive(it.selected)))
                        },
                    ),
                ),
            )
        }
        return JsonNull
    }

    private fun storage(r: Run): Map<String, String> = keys.mapNotNull { k -> r.store.values[k]?.let { k to it } }.toMap()

    private fun jsStorage(after: JsonObject) = after["storage"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }

    /**
     * نشان ردیف‌های WebView با تفاوت‌های ثبت‌شده: قفل از ذخیره (اصلاح ۱ + B114)؛ **B154** (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۷:۱۴): ردیف
     * چهارم «واحد پول و جداسازی ارقام» در Native حذف شد (WebView همیشه چهار ردیف دارد — همین‌جا assert می‌شود).
     */
    private fun expectedRows(after: JsonObject): List<String> {
        val rows = after["rows"]!!.jsonArray.map { it.jsonObject["badge"]!!.jsonPrimitive.content }
        assertEquals(4, rows.size)
        val st = jsStorage(after)
        val lock = if (SettingsPageRules.lockEnabled(st["hesabno:lock"], st["hesabno:pin"])) SettingsPageRules.ACTIVE else SettingsPageRules.INACTIVE
        return listOf(rows[0], lock, rows[2])
    }

    /** B154: پنجرهٔ «جداسازی ارقام» هرگز باز نمی‌شود ⇒ نمای مورد انتظار Native در جای پنجرهٔ قالب ارقام WebView «هیچ» است. */
    private fun expectedDialog(after: JsonObject): JsonElement {
        val d = after["dialog"]!!
        return if (d is JsonObject && d["kind"]?.jsonPrimitive?.content == "numberFormat") JsonNull else d
    }

    /** B154: Native هرگز `hesabno:numFormat` نمی‌نویسد ⇒ کلیدهای قالب ارقام همان مقدار seed می‌مانند. */
    private fun expectedStorage(s: JsonObject, after: JsonObject): Map<String, String> {
        val seed = seed(s)
        val formatKeys = setOf("hesabno:numFormat", "hesabno:number_format")
        return jsStorage(after).filterKeys { it !in formatKeys } + seed.filterKeys { it in formatKeys }
    }

    private fun nativeRows(r: Run) = r.state.view!!.rows.map { it.badge }

    /** WebView پیام «واحد پول و فرمت…» دارد؛ Native (B154) هیچ پیامی چون ذخیرهٔ قالب ارقام وجود ندارد. */
    private fun expectedToasts(after: JsonObject) = after["toasts"]!!.jsonArray.map { it.jsonPrimitive.content }
        .filter { it != NumberFormatRules.WEBVIEW_TOAST }

    private fun replay(s: JsonObject, check: (index: Int, after: JsonObject, r: Run) -> Unit = { _, _, _ -> }): Run {
        val r = run(s)
        assertEquals("start rows", expectedRows(s["start"]!!.jsonObject), nativeRows(r))
        s["steps"]!!.jsonArray.forEachIndexed { i, el ->
            val st = el.jsonObject
            step(r, st["step"]!!.jsonPrimitive.content, st["arg"])
            check(i, st["after"]!!.jsonObject, r)
        }
        return r
    }

    @Test
    fun everyScenarioMatchesTheRealWebViewCode() {
        for (s in group("scenarios")) {
            val name = s["name"]!!.jsonPrimitive.content
            replay(s) { i, after, r ->
                val where = "$name step $i"
                assertEquals("$where dialog", expectedDialog(after), dialog(r.state))
                assertEquals("$where storage", expectedStorage(s, after), storage(r))
                assertEquals("$where toasts", expectedToasts(after), r.takeToasts())
                // قفل در WebView تا «ذخیره» از state صفحه است؛ مقایسهٔ ردیف‌ها فقط وقتی هیچ پنجره‌ای باز نیست (B114).
                if (after["dialog"] is JsonNull) assertEquals("$where rows", expectedRows(after), nativeRows(r))
            }
        }
    }

    @Test
    fun b154NumberFormatRowIsGoneAndNothingIsSaved() {
        // WebView (سند): «ذخیره» قالب را در `hesabno:numFormat` می‌نویسد، پیام می‌دهد و نشان ردیف چهارم عوض می‌شود.
        val s = scenario("scenarios", "number-format")
        val web = s["steps"]!!.jsonArray.map { it.jsonObject["after"]!!.jsonObject }
        assertEquals("numberFormat", web[0]["dialog"]!!.jsonObject["kind"]!!.jsonPrimitive.content)
        assertEquals(mapOf("hesabno:numFormat" to "slash"), jsStorage(web[2]))
        assertEquals(listOf(NumberFormatRules.WEBVIEW_TOAST), web[2]["toasts"]!!.jsonArray.map { it.jsonPrimitive.content })
        assertEquals("ریال · اسلش (/)", web[2]["rows"]!!.jsonArray[3].jsonObject["badge"]!!.jsonPrimitive.content)
        assertEquals(mapOf("hesabno:numFormat" to "standard"), jsStorage(web.last()))
        // Native (B154): سه ردیف، هیچ پنجره، هیچ نوشتن و هیچ پیامی در هر گام.
        for (name in listOf("number-format", "number-format-legacy-key", "number-format-unknown")) {
            val sc = scenario("scenarios", name)
            val r = replay(sc) { i, _, r ->
                assertNull("$name step $i", r.state.numberFormat)
                assertEquals("$name step $i", 3, r.state.view!!.rows.size)
                assertTrue("$name step $i", r.takeToasts().isEmpty())
            }
            assertEquals(name, seed(sc), r.store.values.toMap())
            assertEquals(name, 0, r.store.upserts)
        }
        assertFalse(SettingsPageRules.view(com.maymoney.app.domain.model.SettingsPageSource()).rows.any {
            it.kind == com.maymoney.app.domain.model.SettingsRowKind.NUMBER_FORMAT
        })
    }

    @Test
    fun webViewRowBadgesAgreeWithStorageWheneverNoDialogIsOpen() {
        // ستون قفل جدول بالا از ذخیره است؛ این‌جا ثابت می‌شود که WebView هم (بیرون از B114/اصلاح ۱) همان نشان را دارد.
        for (s in group("scenarios")) for (el in s["steps"]!!.jsonArray) {
            val after = el.jsonObject["after"]!!.jsonObject
            if (after["dialog"] !is JsonNull) continue
            assertEquals(s["name"].toString(), after["rows"]!!.jsonArray[1].jsonObject["badge"]!!.jsonPrimitive.content, expectedRows(after)[1])
        }
    }

    @Test
    fun androidNotificationBridgeIsNotWiredInC8() {
        val notif = scenario("scenarios", "notifications")
        val webBridge = notif["steps"]!!.jsonArray.last().jsonObject["after"]!!.jsonObject["bridge"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(listOf("requestNotificationPermission", "saveDailyReminderConfig:true:07:30"), webBridge)
        val r = replay(notif)
        assertNull(r.state.notifications)
        assertEquals(mapOf("hesabno:reminder" to "true", "hesabno:reminderTime" to "07:30"), storage(r))
    }

    @Test
    fun b114CloseDiscardsTheUnsavedLockAndPin() {
        val s = scenario("bugs", "B114-close-keeps-unsaved")
        val web = s["steps"]!!.jsonArray.map { it.jsonObject["after"]!!.jsonObject }
        assertEquals("فعال", web[3]["rows"]!!.jsonArray[1].jsonObject["badge"]!!.jsonPrimitive.content)
        assertEquals("1234", web[4]["dialog"]!!.jsonObject["pin"]!!.jsonPrimitive.content)
        val r = replay(s) { i, after, r ->
            assertEquals(jsStorage(after), storage(r))
            if (i == 3) assertEquals("غیرفعال", nativeRows(r)[1])
        }
        val reopened = r.state.security!!
        assertFalse(reopened.lock)
        assertEquals("", reopened.pin)
        assertEquals(0, r.store.upserts)
    }

    @Test
    fun b115UnchangedValidStoredPinSavesWithoutConfirmation() {
        val s = scenario("bugs", "B115-unchanged-pin-needs-confirm")
        val web = s["steps"]!!.jsonArray.last().jsonObject["after"]!!.jsonObject
        assertEquals(listOf(SecuritySettingsRules.TOAST_MISMATCH), web["toasts"]!!.jsonArray.map { it.jsonPrimitive.content })
        val r = replay(s)
        assertNull(r.state.security)
        assertEquals(listOf(SecuritySettingsRules.TOAST_SAVED_ON), r.takeToasts())
        assertEquals(
            mapOf("hesabno:lock" to "true", "hesabno:pin" to "2468", "hesabno:biometric" to "true", "hesabno:permissions" to "{\"biometrics\":true}"),
            storage(r),
        )
        assertEquals(listOf(listOf("hesabno:pin", "hesabno:lock", "hesabno:biometric", "hesabno:permissions")), r.store.batches)
    }

    @Test
    fun b116ArabicIndicDigitsAreAccepted() {
        val s = scenario("bugs", "B116-arabic-digits")
        val web = s["steps"]!!.jsonArray.map { it.jsonObject["after"]!!.jsonObject["dialog"]!!.jsonObject }
        assertEquals("", web[2]["pin"]!!.jsonPrimitive.content)
        assertEquals("", SecuritySettingsRules.webViewSanitize("١٢٣٤"))
        val r = replay(s)
        val u = r.state.security!!
        assertEquals("1234", u.pin)
        assertEquals(SecuritySettingsRules.MSG_MATCH, u.message!!.text)
        assertTrue(u.biometricEnabled)
    }

    @Test
    fun b117InvalidStoredPinIsNeverReadyForBiometric() {
        val s = scenario("bugs", "B117-invalid-stored-pin-ready")
        val web = s["steps"]!!.jsonArray.map { it.jsonObject["after"]!!.jsonObject["dialog"]!!.jsonObject }
        assertEquals(true, web[1]["biometric"]!!.jsonPrimitive.boolean)
        val d = SecurityDraft(lock = true, pin = "12a4", storedPin = "12a4")
        assertTrue(SecuritySettingsRules.webViewPinReady(d))
        assertFalse(SecuritySettingsRules.pinReady(d))
        val r = replay(s)
        val u = r.state.security!!
        assertFalse(u.biometric)
        assertFalse(u.biometricEnabled)
        assertEquals(SecuritySettingsRules.BIOMETRIC_BLOCKED, u.biometricSubtitle)
        // ذخیره بی PIN تازه رد می‌شود؛ هیچ نوشتنی.
        r.store.vm.securitySave()
        assertEquals(0, r.store.upserts)
    }

    @Test
    fun b118InitialDaySelectionComesFromTheStoredValue() {
        val s = scenario("bugs", "B118-eleven-days-selects-one")
        val web = s["steps"]!!.jsonArray.map { it.jsonObject["after"]!!.jsonObject }
        assertEquals("1", web[1]["dialog"]!!.jsonObject["selected"]!!.jsonPrimitive.content)
        assertEquals("1", NotificationSettingsRules.webViewSelection("۲۱:۰۰ · چک وام و قسط ۱۱ روز"))
        assertEquals("3", NotificationSettingsRules.selection("11"))
        val r = replay(s) { i, after, r ->
            if (i == 1) assertEquals("3", r.state.notifications!!.choices.first { it.selected }.value)
        }
        assertEquals(mapOf("hesabno:checkAlertDays" to "3"), storage(r))
    }

    @Test
    fun numberFormatPreviewAndSamplesMatchEveryWebViewFormat() {
        val nf = fixture["numberFormat"]!!.jsonObject
        for ((label, view) in nf) {
            val id = NumberFormatRules.OPTIONS.first { it.label == label }.id
            assertEquals(label, view.jsonObject["preview"]!!.jsonPrimitive.content, NumberFormatRules.preview(id))
            val samples = view.jsonObject["options"]!!.jsonArray.map { it.jsonObject["sample"]!!.jsonPrimitive.content }
            assertEquals(samples, NumberFormatRules.OPTIONS.map { NumberFormatRules.sample(it) })
        }
        assertEquals(NotificationSettingsRules.OPTIONS.map { it.value to it.label },
            fixture["options76"]!!.jsonArray.map { it.jsonObject["value"]!!.jsonPrimitive.content to it.jsonObject["label"]!!.jsonPrimitive.content })
    }

    @Test
    fun biometricIsNeverSavedWithoutAValidPin() {
        // قاعدهٔ مالک: هیچ مسیر «ذخیره» اثر انگشت روشن را بی PIN چهاررقمی معتبر نمی‌نویسد.
        val drafts = listOf(
            SecurityDraft(lock = true, biometric = true, pin = "12", confirm = "12"),
            SecurityDraft(lock = true, biometric = true, pin = "12a4", confirm = "", storedPin = "12a4"),
            SecurityDraft(lock = false, biometric = true, pin = "1234", confirm = "1234"),
        )
        for (d in drafts) {
            val r = SecuritySettingsRules.save(d)
            assertFalse(d.toString(), r.saved && r.biometric)
        }
        assertTrue(SecuritySettingsRules.save(SecurityDraft(lock = true, biometric = true, pin = "1234", confirm = "1234")).biometric)
    }

    @Test
    fun permissionsJsonKeepsOtherKeysAndSkipsInvalidJson() {
        assertEquals("{\"biometrics\":true}", SecurityPermissionsMapper.withBiometrics(null, true))
        assertEquals("{\"a\":1,\"biometrics\":false,\"z\":true}", SecurityPermissionsMapper.withBiometrics("{\"a\":1,\"biometrics\":true,\"z\":true}", false))
        assertNull(SecurityPermissionsMapper.withBiometrics("not json", true))
        assertNull(SecurityPermissionsMapper.withBiometrics("null", true))
        assertNull(SecurityPermissionsMapper.withBiometrics("[1]", true))
    }
}
