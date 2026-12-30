package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.ReminderSource

/** ورودی یادآورهای زمان‌بندی‌شده از پایگاه (فقط خواندن). */
interface ReminderSourceRepository {
    suspend fun load(): ReminderSource
}
