package com.maymoney.app.settings

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.PermissionDeviceRequest
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.usecase.settings.PermissionsWriteRules
import com.maymoney.app.ui.feature.permissions.PermissionsAction
import com.maymoney.app.ui.feature.settings.SettingsAction
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * آزمون تفاضلی «مدیریت دسترسی‌ها» و مجوز «ذخیره اعلان‌ها» (فاز C، C-8c) در برابر **کد واقعی 067**:
 * `tools/js/native-profile-permissions-fixtures.cjs` `vu`/`B4`/`db`/`__hesabnoOnNativePermissionResult`/`__hesabnoRequestDevicePermission`
 * و صفحهٔ `oq` را با یک `HnBridge` جعلی هم‌رفتار `MainActivity` اجرا می‌کند (`settings/js-profile-permissions-fixtures.json`). این
 * آزمون همان گام‌ها را روی ViewModel، `EditPermissionsUseCase` و [com.maymoney.app.data.repository.PermissionsWriteRepositoryImpl]
 * واقعی روی `stored_values` درون‌حافظه ([PermissionsWriteTestStore]) اجرا می‌کند: کارت‌ها، شمار، پیام کوتاه نهایی (WebView گاهی دو
 * پیام پشت هم می‌دهد؛ دیده‌شده دومی است)، پنجرهٔ مجوز و همهٔ کلیدهای ذخیره برابرند. B124…B127 جدا سنجیده می‌شوند.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PermissionsWriteRulesTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/settings/js-profile-permissions-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    private fun group(name: String) = fixture[name]!!.jsonArray.map { it.jsonObject }

    private fun scenario(group: String, name: String) = group(group).first { it["name"]!!.jsonPrimitive.content == name }

    private fun store(s: JsonObject): PermissionsWriteTestStore {
        val d = s["device"]!!.jsonObject
        fun b(k: String) = d[k]!!.jsonPrimitive.boolean
        val device = PermissionsWriteTestStore.Device(
            sdk = d["sdk"]!!.jsonPrimitive.int, postNotifications = b("postNotifications"), notificationsEnabled = b("notificationsEnabled"),
            sms = b("sms"), camera = b("camera"), storage = b("storage"),
        )
        return PermissionsWriteTestStore(s["seed"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }, device)
    }

    private fun key(name: String) = PermissionKey.entries.first { it.key == name }

    /** یک گام مولد روی Native؛ `deviceResult` مسیر «ذخیره اعلان‌ها» است (صفحهٔ دسترسی‌ها بسته). */
    private fun step(st: PermissionsWriteTestStore, step: List<String>) {
        when (step[0]) {
            "toggle" -> st.vm.toggle(key(step[1]))
            "reset" -> st.vm.onAction(PermissionsAction.RESET)
            "grantAll" -> st.vm.onAction(PermissionsAction.GRANT_ALL)
            "answer" -> {
                val request = st.vm.state.value.deviceRequest!!.request
                request.keys.forEach { st.device.answer(it, step[1].toBooleanStrict()) }
                st.vm.deviceRequestDone()
            }
            "deviceResult" -> {
                st.settings.onAction(SettingsAction.NOTIFICATIONS)
                st.settings.saveNotifications()
                val request = st.settings.state.value.deviceRequest!!.request
                assertEquals(PermissionDeviceRequest(listOf(PermissionKey.NOTIFICATIONS)), request)
                st.device.answer(key(step[1]), step[2].toBooleanStrict())
                st.settings.deviceRequestDone()
                st.vm.refresh()
            }
            else -> error("unknown step ${step[0]}")
        }
    }

    private fun steps(s: JsonObject) = s["steps"]!!.jsonArray.map { it.jsonObject }

    private fun stepOf(o: JsonObject) = o["step"]!!.jsonArray.map { it.jsonPrimitive.content }

    private fun cards(st: PermissionsWriteTestStore) = st.vm.state.value.view!!.cards.map { it.granted }

    private fun webCards(after: JsonObject) = after["cards"]!!.jsonArray.map { it.jsonObject["granted"]!!.jsonPrimitive.boolean }

    private fun webStorage(after: JsonObject) = after["storage"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }

    private fun lastToast(after: JsonObject) = after["toasts"]!!.jsonArray.lastOrNull()?.jsonPrimitive?.content?.let(TransactionToastUi::clean)

    private fun takeToast(st: PermissionsWriteTestStore): String? = st.vm.state.value.toast?.text.also { st.vm.consumeToast() }

    @Test
    fun everyScenarioMatchesTheRealWebViewCode() {
        val names = mutableListOf<String>()
        for (s in group("permissions")) {
            val name = s["name"]!!.jsonPrimitive.content
            names += name
            val st = store(s)
            steps(s).forEach { o ->
                val step = stepOf(o)
                val after = o["after"]!!.jsonObject
                if (step[0] != "open") step(st, step)
                val label = "$name ${step.joinToString(":")}"
                assertEquals(label, webCards(after), cards(st))
                assertEquals(label, after["count"]!!.jsonPrimitive.content, st.vm.state.value.view!!.countText)
                assertEquals(label, webStorage(after), st.values.toMap())
                val toast = takeToast(st)
                if (step[0] != "deviceResult") assertEquals(label, lastToast(after), toast)
                val dialog = after["dialog"]!!.jsonPrimitive.takeIf { it.isString }?.content
                val pending = st.vm.state.value.deviceRequest?.request
                if (step[0] != "deviceResult") {
                    assertEquals(label, dialog?.let { listOf(key(it)) } ?: emptyList<PermissionKey>(), pending?.keys ?: emptyList<PermissionKey>())
                }
                val settingsOpened = after["log"]!!.jsonArray.any { it.jsonPrimitive.content == "openAppNotificationSettings" }
                if (settingsOpened) assertEquals(label, PermissionDeviceRequest(emptyList(), openSettings = true), pending)
            }
        }
        assertEquals(16, names.size)
    }

    @Test
    fun b124BiometricNeedsTheLockAndAValidPin() {
        val s = scenario("permissionBugs", "B124-biometric-without-pin")
        val web = steps(s)[1]["after"]!!.jsonObject
        assertEquals("true", webStorage(web)["hesabno:biometric"])
        val st = store(s)
        st.vm.toggle(PermissionKey.BIOMETRICS)
        assertEquals(emptyMap<String, String>(), st.values.toMap())
        assertEquals(0, st.upserts)
        assertFalse(cards(st)[4])
        assertEquals(PermissionsWriteRules.TOAST_BIOMETRIC_BLOCKED, takeToast(st))
        // PIN نامعتبر یا قفل خاموش هم کافی نیست.
        assertFalse(PermissionsWriteRules.biometricAllowed("true", "12a4"))
        assertFalse(PermissionsWriteRules.biometricAllowed("false", "1234"))
        assertTrue(PermissionsWriteRules.biometricAllowed("true", "1234"))
        assertTrue(PermissionsWriteRules.webViewBiometricAllowed(null, null))
    }

    @Test
    fun b125FirstWriteKeepsOtherGrantsAndNeverResyncsBiometric() {
        val first = scenario("permissionBugs", "B125-first-write-turns-off-os-grants")
        assertEquals("(۲ از ۷ فعال)", steps(first)[1]["after"]!!.jsonObject["count"]!!.jsonPrimitive.content)
        val st = store(first)
        assertEquals("(۵ از ۷ فعال)", st.vm.state.value.view!!.countText)
        st.vm.toggle(PermissionKey.CAMERA)
        assertEquals(listOf(true, true, true, false, false, false, true), cards(st))
        assertEquals(mapOf("hesabno:permissions" to """{"camera":false}"""), st.values.toMap())
        assertEquals(listOf("storage", "sms", "notifications", "camera", "biometrics", "clipboard", "network"),
            PermissionsWriteRules.webViewMergedKeys(emptyList(), listOf("camera")))

        val stale = scenario("permissionBugs", "B125-stale-biometric-resync")
        assertEquals("true", webStorage(steps(stale)[1]["after"]!!.jsonObject)["hesabno:biometric"])
        val st2 = store(stale)
        st2.vm.toggle(PermissionKey.NETWORK)
        assertEquals("false", st2.values["hesabno:biometric"])
        assertNull(st2.values["hesabno:sms"])
        assertEquals(
            """{"storage":true,"sms":false,"notifications":false,"camera":false,"biometrics":true,"clipboard":false,"network":false}""",
            st2.values["hesabno:permissions"],
        )
        assertFalse(cards(st2)[4])
    }

    @Test
    fun b126GrantAllAsksAllDevicePermissionsInOneDialog() {
        val s = scenario("permissionBugs", "B126-grant-all-concurrent-requests")
        val webLog = steps(s)[1]["after"]!!.jsonObject["log"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertTrue(webLog.containsAll(listOf("requestIgnored:sms", "requestIgnored:camera")))
        val webAfter = LegacyJson.parseToJsonElement(webStorage(steps(s)[1]["after"]!!.jsonObject).getValue("hesabno:permissions")).jsonObject
        assertEquals(false, webAfter["smsGranted"]!!.jsonPrimitive.boolean)
        val st = store(s)
        st.vm.onAction(PermissionsAction.GRANT_ALL)
        assertEquals(TransactionToastUi.clean(PermissionsWriteRules.TOAST_GRANT_ALL), takeToast(st))
        assertEquals(PermissionDeviceRequest(listOf(PermissionKey.NOTIFICATIONS, PermissionKey.SMS, PermissionKey.CAMERA)), st.vm.state.value.deviceRequest!!.request)
        // پاسخ‌های بی‌درنگ: کلیپ‌بورد (B127)؛ بیومتریک بی PIN کنار رفت (B124)؛ حافظه و شبکه از قبل مجاز.
        assertEquals("""{"clipboard":true,"clipboardGranted":true}""", st.values["hesabno:permissions"])
        assertEquals(listOf(true, false, false, false, false, true, true), cards(st))
        PermissionKey.entries.forEach { st.device.answer(it, true) }
        st.vm.deviceRequestDone()
        assertNull(st.vm.state.value.deviceRequest)
        assertEquals(listOf(true, true, true, true, false, true, true), cards(st))
        assertEquals(
            """{"clipboard":true,"clipboardGranted":true,"notifications":true,"sms":true,"smsGranted":true,"camera":true,"cameraGranted":true}""",
            st.values["hesabno:permissions"],
        )
        assertEquals("true", st.values["hesabno:sms"])
        assertNull(st.values["hesabno:biometric"])
        assertEquals(TransactionToastUi.clean(PermissionsWriteRules.toastDeviceResult(PermissionKey.CAMERA, true)), takeToast(st))
    }

    @Test
    fun b127ClipboardIsGrantedAtOnce() {
        val s = scenario("permissionBugs", "B127-clipboard-never-granted")
        val web = steps(s)[1]["after"]!!.jsonObject
        assertFalse(webCards(web)[5])
        val st = store(s)
        st.vm.toggle(PermissionKey.CLIPBOARD)
        assertTrue(cards(st)[5])
        assertEquals(TransactionToastUi.clean(PermissionsWriteRules.toastGranted(PermissionKey.CLIPBOARD)), takeToast(st))
        assertEquals(
            webStorage(web).getValue("hesabno:permissions").replace("\"clipboard\":false", "\"clipboard\":true").replace("\"clipboardGranted\":false", "\"clipboardGranted\":true"),
            st.values["hesabno:permissions"],
        )
        assertNull(st.vm.state.value.deviceRequest)

        // «اعطای همه» با مجوزهای داده‌شدهٔ گوشی: همه همان WebView، جز کلیپ‌بورد که فعال می‌شود.
        val all = scenario("permissionBugs", "B127-grant-all-granted-os")
        val webAll = steps(all)[1]["after"]!!.jsonObject
        val st2 = store(all)
        st2.vm.onAction(PermissionsAction.GRANT_ALL)
        assertNull(st2.vm.state.value.deviceRequest)
        assertEquals(webCards(webAll).toMutableList().also { it[5] = true }, cards(st2))
        val expected = webStorage(webAll).toMutableMap()
        expected["hesabno:permissions"] = expected.getValue("hesabno:permissions").replace("\"clipboard\":false", "\"clipboard\":true")
            .replace("\"clipboardGranted\":false", "\"clipboardGranted\":true")
        assertEquals(expected, st2.values.toMap())
    }

    @Test
    fun saveNotificationsAsksOnlyWhenTheReminderIsOnAndNotYetGranted() {
        val off = PermissionsWriteTestStore(mapOf("hesabno:reminder" to "false"))
        off.settings.onAction(SettingsAction.NOTIFICATIONS)
        off.settings.saveNotifications()
        assertNull(off.settings.state.value.deviceRequest)
        val granted = PermissionsWriteTestStore(emptyMap(), PermissionsWriteTestStore.Device(postNotifications = true))
        granted.settings.onAction(SettingsAction.NOTIFICATIONS)
        granted.settings.saveNotifications()
        assertNull(granted.settings.state.value.deviceRequest)
        assertEquals(0, granted.upserts)
        val legacy = PermissionsWriteTestStore(emptyMap(), PermissionsWriteTestStore.Device(sdk = 30, notificationsEnabled = false))
        legacy.settings.onAction(SettingsAction.NOTIFICATIONS)
        legacy.settings.saveNotifications()
        assertEquals(PermissionDeviceRequest(emptyList(), openSettings = true), legacy.settings.state.value.deviceRequest!!.request)
        legacy.settings.deviceRequestDone()
        assertEquals(0, legacy.upserts)
        assertEquals(TransactionToastUi.clean(com.maymoney.app.domain.usecase.settings.NotificationSettingsRules.TOAST_SAVED), legacy.settings.state.value.toast?.text)
    }

    @Test
    fun withoutTheUseCaseNothingIsWrittenOrRequested() {
        val st = PermissionsWriteTestStore(emptyMap())
        val readOnly = com.maymoney.app.ui.feature.permissions.PermissionsViewModel(
            com.maymoney.app.domain.usecase.settings.GetPermissionsPageUseCase(
                object : com.maymoney.app.domain.repository.SettingsPageRepository {
                    override suspend fun getSettingsSource() = error("unused")
                    override suspend fun getStoredPermissions() = com.maymoney.app.domain.model.StoredPermissions()
                },
                st.device,
            ),
            object : com.maymoney.app.domain.repository.StoredValueRepository {
                override suspend fun get(storageKey: String) = null
                override suspend fun getAll() = emptyList<com.maymoney.app.domain.model.StoredValue>()
                override suspend fun save(value: com.maymoney.app.domain.model.StoredValue) = error("no writes")
            },
        )
        readOnly.toggle(PermissionKey.CAMERA)
        readOnly.onAction(PermissionsAction.RESET)
        readOnly.onAction(PermissionsAction.GRANT_ALL)
        assertNull(readOnly.state.value.toast)
        assertNull(readOnly.state.value.deviceRequest)
        assertEquals(0, st.upserts)
    }
}
