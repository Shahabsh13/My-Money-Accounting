package com.maymoney.app.domain.usecase.lock

import com.maymoney.app.domain.model.AutoLockChoice
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.repository.DevicePreferenceRepository

/** B212: خواندن/نوشتن «قفل خودکار» در `device_preferences` ([DevicePreferenceKey.LOCK_AUTO]؛ هرگز `stored_values` یا پشتیبان). */
class AutoLockUseCase(private val prefs: DevicePreferenceRepository) {
    fun choice(): AutoLockChoice = AutoLockRules.parse(prefs.get(DevicePreferenceKey.LOCK_AUTO))

    /** گزینهٔ [id]؛ شناسهٔ ناشناخته ⇒ هیچ (false). */
    fun set(id: String): Boolean {
        val c = AutoLockRules.valid(id) ?: return false
        prefs.put(mapOf(DevicePreferenceKey.LOCK_AUTO to c.id))
        return true
    }
}
