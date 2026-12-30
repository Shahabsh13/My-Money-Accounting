package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.NotificationEntry

/** صندوق اعلان‌ها (`hesabno:notification-center:v1`). [list] فقط اعلان‌های معتبر (`valid` در 000b) را می‌دهد. */
interface NotificationCenterRepository {
    suspend fun list(): List<NotificationEntry>

    suspend fun save(entries: List<NotificationEntry>)
}
