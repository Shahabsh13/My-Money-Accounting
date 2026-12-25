package com.maymoney.app.data.repository

import com.maymoney.app.data.mapper.SmsPatternJsonMapper
import com.maymoney.app.domain.model.SmsPattern
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.SmsPatternRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** الگوهای پیامک در `stored_values` پایگاه پیش‌نمایش Native (همان کلید WebView؛ هرگز `kv_store`). */
class SmsPatternRepositoryImpl(private val storedValues: StoredValueRepository) : SmsPatternRepository {
    override suspend fun getAll(): List<SmsPattern> = withContext(Dispatchers.IO) {
        SmsPatternJsonMapper.fromJson(storedValues.get(KEY)?.rawValue)
    }

    override suspend fun saveAll(patterns: List<SmsPattern>) = withContext(Dispatchers.IO) {
        storedValues.save(StoredValue(KEY, SmsPatternJsonMapper.toJson(patterns)))
    }

    companion object {
        const val KEY = "hesabno:payambank:custom_patterns"
    }
}
