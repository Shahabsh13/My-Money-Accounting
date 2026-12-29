package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.domain.model.LaunchLockSource
import com.maymoney.app.domain.repository.LaunchLockRepository
import com.maymoney.app.domain.usecase.lock.LaunchLockRules

/** قفل شروع در `stored_values` پایگاه Native؛ نوشتن فقط `hesabno:lock`/`hesabno:biometric` (هرگز PIN، ارز یا `kv_store`). */
class LaunchLockRepositoryImpl(private val values: StoredValueDao) : LaunchLockRepository {
    override suspend fun source(): LaunchLockSource = LaunchLockSource(
        lockRaw = values.get(LaunchLockRules.KEY_LOCK)?.rawValue,
        pinRaw = values.get(LaunchLockRules.KEY_PIN)?.rawValue,
        biometricRaw = values.get(LaunchLockRules.KEY_BIOMETRIC)?.rawValue,
    )

    override suspend fun write(values: List<Pair<String, String>>) {
        values.forEach { (key, value) ->
            require(key == LaunchLockRules.KEY_LOCK || key == LaunchLockRules.KEY_BIOMETRIC) { "the launch lock never writes $key" }
            this.values.upsert(StoredValueEntity(key, value))
        }
    }
}
