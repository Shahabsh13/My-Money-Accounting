package com.maymoney.app.domain.usecase.settings

import com.maymoney.app.domain.model.DeviceRequestKind
import com.maymoney.app.domain.model.PermissionDeviceRequest
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.model.PermissionsOutcome
import com.maymoney.app.domain.model.PermissionsPageSource
import com.maymoney.app.domain.model.PermissionsPageView
import com.maymoney.app.domain.repository.DevicePermissionRepository
import com.maymoney.app.domain.repository.PermissionsWriteRepository
import com.maymoney.app.domain.repository.SettingsPageRepository

/**
 * کنش‌های نوشتنی «مدیریت دسترسی‌ها» و درخواست مجوز «ذخیره اعلان‌ها» (فاز C، C-8c). وضعیت هر کلید همان `B4` است
 * ([PermissionsPageRules.granted])؛ نوشتن فقط با [write] در `stored_values` پایگاه پیش‌نمایش. پنجرهٔ مجوز اندروید را خود
 * use case باز نمی‌کند: [PermissionsOutcome.request] را صفحه به میزبان می‌دهد و نتیجه با [deviceResult] برمی‌گردد (همان
 * `onRequestPermissionsResult` ⇒ `__hesabnoOnNativePermissionResult` در `MainActivity`).
 */
class EditPermissionsUseCase(
    private val page: SettingsPageRepository,
    private val device: DevicePermissionRepository,
    private val write: PermissionsWriteRepository,
) {
    suspend fun view(): PermissionsPageView = PermissionsPageRules.view(source())

    private suspend fun source() = PermissionsPageSource(page.getStoredPermissions(), device.current())

    /**
     * وضعیت فعلی هر دسترسی (`B4`، [PermissionsPageRules.granted]) بی هیچ نوشتن. گام «دسترسی‌های برنامه» اجرای اول (217،
     * `readCurrentPermsState` ⇒ `__hesabnoRefreshPermissionsState`) همین را می‌خواند تا هر دو صفحه یک قاعده داشته باشند.
     */
    suspend fun granted(): Map<PermissionKey, Boolean> = PermissionsPageRules.granted(source())

    /** کلید یک دسترسی (`m`): روشن ⇒ `db({[g]: false})`، خاموش ⇒ درخواست مجوز. */
    suspend fun toggle(key: PermissionKey): PermissionsOutcome {
        if (PermissionsPageRules.granted(source()).getValue(key)) {
            write.apply(PermissionsWriteRules.offPatch(key))
            return PermissionsOutcome(PermissionsWriteRules.toastOff(key))
        }
        return when (val r = request(key)) {
            Request.Granted -> PermissionsOutcome(PermissionsWriteRules.toastGranted(key))
            Request.Blocked -> PermissionsOutcome(PermissionsWriteRules.TOAST_BIOMETRIC_BLOCKED)
            is Request.Device -> PermissionsOutcome(PermissionsWriteRules.toastPending(key), r.request)
        }
    }

    /** «بازنشانی پیش‌فرض» (`b` = `db(vu)`). */
    suspend fun reset(): PermissionsOutcome {
        write.reset()
        return PermissionsOutcome(PermissionsWriteRules.TOAST_RESET)
    }

    /**
     * «اعطای همه» (`p`): هر دسترسی خاموش به ترتیب `p` درخواست می‌شود؛ پاسخ‌های بی‌درنگ همان لحظه نوشته می‌شوند و همهٔ مجوزهای
     * اندرویدی در **یک** پنجره (B126). بیومتریک بی PIN معتبر کنار می‌رود (B124).
     */
    suspend fun grantAll(): PermissionsOutcome {
        val granted = PermissionsPageRules.granted(source())
        val dialog = mutableListOf<PermissionKey>()
        var settings = false
        PermissionsWriteRules.GRANT_ALL_ORDER.filter { granted[it] != true }.forEach { key ->
            when (val r = request(key)) {
                is Request.Device -> {
                    dialog += r.request.keys
                    settings = settings || r.request.openSettings
                }
                else -> Unit
            }
        }
        val request = if (dialog.isEmpty() && !settings) null else PermissionDeviceRequest(dialog, settings)
        return PermissionsOutcome(PermissionsWriteRules.TOAST_GRANT_ALL, request)
    }

    /**
     * نتیجهٔ پنجرهٔ مجوز اندروید برای [keys]: پذیرفته‌شدن هر کلید از وضعیت واقعی گوشی پس از پنجره (پیامک هر دو مجوز را می‌خواهد،
     * مثل کد 1003 `MainActivity`) و نوشتن `{[key]: ok, …Granted}`. پیام کوتاه، پیام رویداد آخرین کلید است.
     */
    suspend fun deviceResult(keys: List<PermissionKey>): PermissionsOutcome {
        if (keys.isEmpty()) return PermissionsOutcome(null)
        val state = device.current()
        val patch = mutableListOf<Pair<String, Boolean>>()
        var last: Pair<PermissionKey, Boolean>? = null
        keys.distinct().forEach { key ->
            val ok = when (key) {
                PermissionKey.STORAGE -> state.storage
                PermissionKey.NOTIFICATIONS -> state.notifications
                PermissionKey.SMS -> state.sms
                PermissionKey.CAMERA -> state.camera
                else -> true
            }
            patch += PermissionsWriteRules.resultPatch(key, ok)
            last = key to ok
        }
        write.apply(patch)
        val (key, ok) = last!!
        return PermissionsOutcome(PermissionsWriteRules.toastDeviceResult(key, ok))
    }

    /**
     * «ذخیره اعلان‌ها» با یادآوری روشن (`__hesabnoRequestNotificationPermission` ⇒ `HnBridge.requestNotificationPermission`):
     * مجوز داده‌شده ⇒ هیچ (پل `true` و هیچ نوشتنی)؛ وگرنه پنجرهٔ سیستم یا صفحهٔ اعلان‌های برنامه. نتیجهٔ پنجره با [deviceResult].
     */
    fun notificationRequest(): PermissionDeviceRequest? = when (device.requestKind(PermissionKey.NOTIFICATIONS)) {
        DeviceRequestKind.GRANTED -> null
        DeviceRequestKind.RUNTIME_DIALOG -> PermissionDeviceRequest(listOf(PermissionKey.NOTIFICATIONS))
        DeviceRequestKind.APP_SETTINGS -> PermissionDeviceRequest(emptyList(), openSettings = true)
    }

    /** `__hesabnoRequestDevicePermission(key)` برای کلید خاموش. */
    private suspend fun request(key: PermissionKey): Request {
        if (key == PermissionKey.BIOMETRICS) {
            val s = page.getSettingsSource()
            if (!PermissionsWriteRules.biometricAllowed(s.lockRaw, s.pinRaw)) return Request.Blocked
        }
        if (key in PermissionsWriteRules.DEVICE_BACKED) {
            when (device.requestKind(key)) {
                DeviceRequestKind.RUNTIME_DIALOG -> return Request.Device(PermissionDeviceRequest(listOf(key)))
                DeviceRequestKind.APP_SETTINGS -> return Request.Device(PermissionDeviceRequest(emptyList(), openSettings = true))
                DeviceRequestKind.GRANTED -> Unit
            }
        }
        write.apply(PermissionsWriteRules.resultPatch(key, true))
        return Request.Granted
    }

    private sealed interface Request {
        data object Granted : Request
        data object Blocked : Request
        data class Device(val request: PermissionDeviceRequest) : Request
    }
}
