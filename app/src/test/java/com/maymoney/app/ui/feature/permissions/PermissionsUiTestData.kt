package com.maymoney.app.ui.feature.permissions

import com.maymoney.app.domain.model.DevicePermissionState
import com.maymoney.app.domain.usecase.settings.GetPermissionsPageUseCase
import com.maymoney.app.settings.SettingsTestData
import com.maymoney.app.ui.feature.settings.SettingsUiTestData

/**
 * ViewModel «مدیریت دسترسی‌ها» روی دادهٔ مرجع بند ۵. نماهای تصویری مرجع (`work/ref-item5/permissions-*.png`) در Chromium بی‌پل
 * گرفته شده‌اند؛ معادل اندرویدی آن‌ها «فقط حافظه مجاز» ([storageOnly]) است (۲ از ۷ و ۴ از ۷ همان مرجع).
 */
object PermissionsUiTestData {
    val storageOnly = DevicePermissionState(notifications = false, sms = false, camera = false, storage = true)
    val all = DevicePermissionState(notifications = true, sms = true, camera = true, storage = true)

    /** همان بذر `permissions-granted-*.png` (`capture.cjs`). */
    val grantedSeed = mapOf(
        "hesabno:permissions" to """{"storage":true,"sms":false,"notifications":false,"camera":false,"biometrics":true,"clipboard":true,"clipboardGranted":true,"network":true}""",
        "hesabno:biometric" to "true",
    )

    /** همان بذر `permissions-all-*.png` (`cap2.cjs`). */
    val allSeed = mapOf("hesabno:permissions" to """{"clipboardGranted":true}""", "hesabno:biometric" to "true")

    class Fixture(
        val vm: PermissionsViewModel,
        val dao: SettingsTestData.Dao,
        val stored: SettingsUiTestData.Stored,
        val device: SettingsTestData.Device,
    )

    fun viewModel(theme: String? = null, values: Map<String, String> = emptyMap(), device: DevicePermissionState = storageOnly): Fixture {
        val (repo, dao) = SettingsTestData.uiRepository(values)
        val stored = SettingsUiTestData.Stored(if (theme != null) mutableMapOf("hesabno:theme" to theme) else mutableMapOf())
        val fake = SettingsTestData.Device(device)
        return Fixture(PermissionsViewModel(GetPermissionsPageUseCase(repo, fake), stored), dao, stored, fake)
    }
}
