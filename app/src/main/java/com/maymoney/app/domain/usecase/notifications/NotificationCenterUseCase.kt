package com.maymoney.app.domain.usecase.notifications

import com.maymoney.app.domain.model.NotificationEntry
import com.maymoney.app.domain.repository.NotificationCenterRepository

/** «مرکز اعلان‌ها و یادآوری‌ها» روی [repository] با [NotificationCenterRules]. */
class NotificationCenterUseCase(private val repository: NotificationCenterRepository) {
    suspend fun list(): List<NotificationEntry> = repository.list()

    suspend fun add(title: String, body: String, target: String, createdAt: Long, nativeId: String? = null): NotificationEntry? {
        val before = repository.list()
        val (next, entry) = NotificationCenterRules.add(before, title, body, target, createdAt, nativeId)
        if (next != before) repository.save(next)
        return entry
    }

    suspend fun read(id: String) = repository.save(NotificationCenterRules.read(repository.list(), id))

    suspend fun readNative(nativeId: String) {
        NotificationCenterRules.readNative(repository.list(), nativeId)?.let { repository.save(it) }
    }

    suspend fun readAll() = repository.save(NotificationCenterRules.readAll(repository.list()))
}
