package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.RecurringRuleRecord
import com.maymoney.app.domain.model.ShortcutRecord

/** خواندن فقط-خواندنی دادهٔ صفحهٔ «دوره‌ای و میانبرهای سریع» (بند ۳). هیچ متد نوشتنی ندارد. */
interface RecurringPageRepository {
    /** قواعد `recurring_rules` به ترتیب اصلی `hesabno:recurring_rules`. */
    suspend fun getRules(): List<RecurringRuleRecord>

    /** میانبرهای `shortcuts` به ترتیب اصلی `hesabno:shortcuts`. */
    suspend fun getShortcuts(): List<ShortcutRecord>
}
