package com.maymoney.app.domain.usecase.settings

import com.maymoney.app.domain.model.SettingsPageView
import com.maymoney.app.domain.repository.SettingsPageRepository

/** نمای فقط-خواندنی «تنظیمات پایه» (بند ۵). هیچ چیز نمی‌نویسد و `hesabno:currency` را نمی‌خواند. */
class GetSettingsPageUseCase(private val repository: SettingsPageRepository) {
    suspend operator fun invoke(): SettingsPageView = SettingsPageRules.view(repository.getSettingsSource())
}
