package com.maymoney.app.domain.usecase.reminders

import com.maymoney.app.domain.repository.ReminderSourceRepository
import com.maymoney.app.domain.usecase.notifications.NotificationCenterUseCase
import java.time.ZoneId

/**
 * یادآورهای زمان‌بندی‌شده روی پایگاه ([ReminderRules]): زمان هشدار بعدی، اعلان‌های لحظهٔ هشدار (روزانه + مالیِ تحویل‌نشده) و ثبت
 * هر اعلان فرستاده در صندوق «مرکز اعلان‌ها» ([center]، مثل `notification_history` + `HnNotificationCenter.sync` WebView).
 */
class RemindersUseCase(
    private val source: ReminderSourceRepository,
    private val center: NotificationCenterUseCase,
) {
    /** لحظهٔ هشدار روزانهٔ بعدی پس از [nowMillis]؛ null ⇒ نه یادآور روزانه روشن است و نه قلم مالی هست. */
    suspend fun nextAlarm(nowMillis: Long, zone: ZoneId): Long? =
        ReminderRules.alarmTime(source.load())?.let { ReminderRules.nextAlarm(it, nowMillis, zone) }

    /** اعلان‌های لحظهٔ هشدار روز [today]: روزانه (اگر روشن) و قلم‌های مالیِ موعددار که در [delivered] نیستند. */
    suspend fun due(today: Long, delivered: Set<String>): List<ReminderRules.Notice> {
        val s = source.load()
        return listOfNotNull(ReminderRules.daily(s)) + ReminderRules.deliveries(ReminderRules.plan(s), today, delivered)
    }

    /** `permissions.notifications !== false`. */
    suspend fun notificationsAllowed(): Boolean = source.load().notificationsAllowed

    /** اعلانی که فرستاده شد در صندوق (شناسهٔ سیستمی [nativeId]). */
    suspend fun record(notice: ReminderRules.Notice, createdAt: Long, nativeId: String) {
        center.add(notice.title, notice.body, notice.target, createdAt, nativeId)
    }
}
