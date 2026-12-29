package com.maymoney.app.domain.usecase.lock

import com.maymoney.app.domain.model.LaunchLockPress
import com.maymoney.app.domain.model.LaunchLockStart
import com.maymoney.app.domain.repository.LaunchLockRepository

/**
 * قفل شروع نسخهٔ نصبی ([LaunchLockRules]). PIN هرگز از use case بیرون نمی‌رود: [press] آن را هر بار از `stored_values` می‌خواند
 * (مثل `__safeGet("hesabno:pin")` در هر لمس 067).
 */
class LaunchLockUseCase(private val repository: LaunchLockRepository) {
    /** باز شدن برنامه: ترمیم قفل با PIN نامعتبر (نوشتن) و وضعیت قفل. */
    suspend fun start(): LaunchLockStart {
        val source = repository.source()
        val repair = LaunchLockRules.repairWrites(source)
        if (repair.isNotEmpty()) repository.write(repair)
        return LaunchLockRules.start(source)
    }

    suspend fun press(entered: String, key: String): LaunchLockPress =
        LaunchLockRules.press(entered, key, repository.source().pinRaw)
}
