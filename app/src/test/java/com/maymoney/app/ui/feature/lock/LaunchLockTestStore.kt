package com.maymoney.app.ui.feature.lock

import com.maymoney.app.domain.model.LaunchLockSource
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.LaunchLockRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.repository.DevicePreferenceRepository
import com.maymoney.app.domain.usecase.lock.AutoLockUseCase
import com.maymoney.app.domain.usecase.lock.LaunchLockUseCase

/** `stored_values` درون‌حافظه برای آزمون‌های قفل شروع؛ ViewModel واقعی. خواندن/نوشتن ارز آزمون را می‌شکند. */
class LaunchLockTestStore(seed: Map<String, String>, theme: String? = null, autoLockRaw: String? = null) {
    /** B212: `device_preferences` درون‌حافظه (فقط کلید «قفل خودکار»). */
    val prefs: MutableMap<String, String> = LinkedHashMap<String, String>().also { m -> autoLockRaw?.let { m[DevicePreferenceKey.LOCK_AUTO] = it } }
    val values = LinkedHashMap(seed)

    private val repository = object : LaunchLockRepository {
        override suspend fun source() = LaunchLockSource(values["hesabno:lock"], values["hesabno:pin"], values["hesabno:biometric"])
        override suspend fun write(values: List<Pair<String, String>>) {
            values.forEach { (k, v) -> this@LaunchLockTestStore.values[k] = v }
        }
    }

    private val stored = object : StoredValueRepository {
        override suspend fun get(storageKey: String): StoredValue? {
            check(storageKey != "hesabno:currency")
            return if (storageKey == "hesabno:theme" && theme != null) StoredValue(storageKey, theme) else null
        }
        override suspend fun getAll() = emptyList<StoredValue>()
        override suspend fun save(value: StoredValue) = error("the launch lock never writes through StoredValueRepository")
    }

    private val devicePrefs = object : DevicePreferenceRepository {
        override fun get(key: String): String? = prefs[key]
        override fun put(values: Map<String, String>) { prefs.putAll(values) }
        override fun remove(keys: Collection<String>) { keys.forEach { prefs.remove(it) } }
    }

    val autoLock = AutoLockUseCase(devicePrefs)

    val vm = LaunchLockViewModel(LaunchLockUseCase(repository), stored, autoLock)

    companion object {
        val LOCKED = mapOf("hesabno:lock" to "true", "hesabno:pin" to "1234", "hesabno:biometric" to "false")
        val BIOMETRIC = LOCKED + ("hesabno:biometric" to "true")
    }
}
