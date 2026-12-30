package com.maymoney.app.domain.usecase.notifications

import com.maymoney.app.domain.model.NotificationEntry
import java.time.Instant
import java.time.ZoneOffset

/**
 * قاعده‌های صندوق اعلان‌ها (`000b-notification-center.js`): [add] = `add(info)` (یکتاسازی با `key` = عنوان|متن|مقصد|تاریخ UTC
 * روز ساخت؛ اعلان تکراری فقط شناسهٔ سیستمی تازه را به `nativeIds` می‌افزاید)، [read] = `read(id)`، [readAll] و [unread].
 * دیدن فهرست چیزی را خوانده نمی‌کند (مثل WebView).
 */
object NotificationCenterRules {
    /** `[title, body, target, new Date(at).toISOString().slice(0, 10)].join("|")`. */
    fun key(title: String, body: String, target: String, createdAt: Long): String =
        listOf(title, body, target, Instant.ofEpochMilli(createdAt).atOffset(ZoneOffset.UTC).toLocalDate().toString()).joinToString("|")

    /**
     * `add({title, body, target, createdAt, id})`: عنوان خالی (پس از trim) ⇒ بی تغییر و null. اعلان تازه در ابتدای فهرست و فهرست به
     * ترتیب نزولی زمان. نتیجه: فهرست تازه و اعلان (تازه یا موجود).
     */
    fun add(
        entries: List<NotificationEntry>,
        title: String,
        body: String,
        target: String,
        createdAt: Long,
        nativeId: String? = null,
    ): Pair<List<NotificationEntry>, NotificationEntry?> {
        if (title.isBlank()) return entries to null
        val k = key(title, body, target, createdAt)
        val old = entries.firstOrNull { it.key == k }
        if (old != null) {
            if (nativeId == null || nativeId in aliases(old)) return entries to old
            val merged = old.copy(nativeIds = aliases(old) + nativeId)
            return entries.map { if (it === old) merged else it } to merged
        }
        val n = NotificationEntry(nativeId, listOfNotNull(nativeId), nativeId ?: k, k, title, body, target, createdAt, false)
        return (listOf(n) + entries).sortedByDescending { it.createdAt } to n
    }

    /** `aliases(n)`: `nativeIds` + `nativeId` (تکرار مثل WebView نگه داشته می‌شود). */
    fun aliases(n: NotificationEntry): List<String> = n.nativeIds + listOfNotNull(n.nativeId)

    fun read(entries: List<NotificationEntry>, id: String): List<NotificationEntry> = entries.map { if (it.id == id) it.copy(read = true) else it }

    /** `readNative(id)`: اعلانی که این شناسهٔ سیستمی را دارد. */
    fun readNative(entries: List<NotificationEntry>, nativeId: String): List<NotificationEntry>? =
        entries.firstOrNull { nativeId in aliases(it) }?.let { read(entries, it.id) }

    fun readAll(entries: List<NotificationEntry>): List<NotificationEntry> = entries.map { it.copy(read = true) }

    fun unread(entries: List<NotificationEntry>): Int = entries.count { !it.read }
}
