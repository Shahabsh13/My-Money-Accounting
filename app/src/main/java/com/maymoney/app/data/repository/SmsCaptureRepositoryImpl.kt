package com.maymoney.app.data.repository

import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.model.SuspiciousSms
import com.maymoney.app.domain.repository.DevicePreferenceRepository
import com.maymoney.app.domain.repository.SmsCaptureRepository
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * [SmsCaptureRepository] روی جدول `device_preferences` (فاز D، D-1) — بی جدول و بی migration تازه: هر کلید یک سطر متنی (حساب به
 * خاطر سپرده = `id:<شناسه>`/`name:<نام>`، فرستنده‌ها شیء JSON، نامفهوم‌ها آرایهٔ JSON). مثل بقیهٔ `device_preferences` بیرون از
 * پشتیبان JSON است؛ متن خراب ⇒ خالی.
 */
class SmsCaptureRepositoryImpl(private val prefs: DevicePreferenceRepository) : SmsCaptureRepository {
    private val json = Json { ignoreUnknownKeys = true }

    override fun rememberedAccount(key: String): String? = prefs.get(DevicePreferenceKey.SMS_ACCOUNT_PREFIX + key)?.takeIf { it.isNotEmpty() }

    override fun rememberAccount(keys: Collection<String>, ref: String) {
        if (keys.isEmpty() || ref.isEmpty()) return
        prefs.put(keys.associate { DevicePreferenceKey.SMS_ACCOUNT_PREFIX + it to ref })
    }

    override fun senders(): Map<String, String> {
        val raw = prefs.get(DevicePreferenceKey.SMS_SENDERS) ?: return emptyMap()
        val obj = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return emptyMap()
        return obj.mapNotNull { (k, v) -> (v as? JsonPrimitive)?.takeIf { it.isString }?.content?.let { k to it } }.toMap()
    }

    override fun setSender(sender: String, bankId: String) {
        if (sender.isEmpty() || bankId.isEmpty()) return
        val next = senders() + (sender to bankId)
        prefs.put(mapOf(DevicePreferenceKey.SMS_SENDERS to JsonObject(next.mapValues { JsonPrimitive(it.value) }).toString()))
    }

    override fun suspicious(): List<SuspiciousSms> {
        val raw = prefs.get(DevicePreferenceKey.SMS_SUSPICIOUS) ?: return emptyList()
        val arr = runCatching { json.parseToJsonElement(raw) as? JsonArray }.getOrNull() ?: return emptyList()
        return arr.mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            fun text(k: String) = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
            val id = text("id") ?: return@mapNotNull null
            val body = text("body") ?: return@mapNotNull null
            SuspiciousSms(id, text("sender").orEmpty(), body, (o["timestamp"] as? JsonPrimitive)?.longOrNull ?: 0L, text("bankName").orEmpty())
        }
    }

    override fun saveSuspicious(items: List<SuspiciousSms>) {
        if (items.isEmpty()) {
            prefs.remove(listOf(DevicePreferenceKey.SMS_SUSPICIOUS))
            return
        }
        val arr = JsonArray(
            items.map {
                JsonObject(
                    mapOf(
                        "id" to JsonPrimitive(it.id), "sender" to JsonPrimitive(it.sender), "body" to JsonPrimitive(it.body),
                        "timestamp" to JsonPrimitive(it.timestamp), "bankName" to JsonPrimitive(it.bankName),
                    ),
                )
            },
        )
        prefs.put(mapOf(DevicePreferenceKey.SMS_SUSPICIOUS to arr.toString()))
    }
}
