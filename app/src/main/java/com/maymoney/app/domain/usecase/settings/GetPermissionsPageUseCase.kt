package com.maymoney.app.domain.usecase.settings

import com.maymoney.app.domain.model.PermissionsPageSource
import com.maymoney.app.domain.model.PermissionsPageView
import com.maymoney.app.domain.repository.DevicePermissionRepository
import com.maymoney.app.domain.repository.SettingsPageRepository

/**
 * نمای فقط-خواندنی «مدیریت دسترسی‌ها» (بند ۵): مقدارهای ذخیره‌شده + وضعیت واقعی مجوزهای اندروید. هیچ چیز نمی‌نویسد
 * (برخلاف کلیدهای صفحه در WebView) و هیچ مجوزی درخواست نمی‌کند.
 */
class GetPermissionsPageUseCase(
    private val repository: SettingsPageRepository,
    private val device: DevicePermissionRepository,
) {
    suspend operator fun invoke(): PermissionsPageView =
        PermissionsPageRules.view(PermissionsPageSource(repository.getStoredPermissions(), device.current()))
}
