package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.RecurringRuleDao
import com.maymoney.app.data.local.dao.ShortcutDao
import com.maymoney.app.data.mapper.RecurringPageMapper
import com.maymoney.app.domain.model.RecurringRuleRecord
import com.maymoney.app.domain.model.ShortcutRecord
import com.maymoney.app.domain.repository.RecurringPageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * خواندن فقط-خواندنی جدول‌های `recurring_rules` و `shortcuts` برای صفحهٔ «دوره‌ای و میانبرهای سریع» (بند ۳). هیچ متد نوشتنی
 * صدا زده نمی‌شود؛ ثبت نوبت، توقف، ویرایش، حذف و جابه‌جایی فقط ظاهرند.
 */
class RecurringPageRepositoryImpl(
    private val rules: RecurringRuleDao,
    private val shortcuts: ShortcutDao,
) : RecurringPageRepository {
    override suspend fun getRules(): List<RecurringRuleRecord> =
        withContext(Dispatchers.IO) { rules.getAll().map(RecurringPageMapper::rule) }

    override suspend fun getShortcuts(): List<ShortcutRecord> =
        withContext(Dispatchers.IO) { shortcuts.getAll().map(RecurringPageMapper::shortcut) }
}
