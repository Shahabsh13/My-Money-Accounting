package com.maymoney.app.ui.feature.cheques

import com.maymoney.app.data.mapper.ChequeRecordMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.repository.BankLogoRepositoryImpl
import com.maymoney.app.domain.model.ChequeRecord
import com.maymoney.app.domain.model.ChequeReplacementPayment
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.ChequePageRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.cheques.GetChequePageUseCase
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** دادهٔ مرجع ۵i (`cheques/cheques-reference.json`) با مخزن‌های جعلی فقط-خواندنی که هر نوشتن را می‌شمارند. */
object ChequesTestData {
    val fixture: JsonObject by lazy {
        Json.parseToJsonElement(
            ChequesTestData::class.java.getResourceAsStream("/cheques/cheques-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    class Repo(key: String = "transactions") : ChequePageRepository {
        private val tx = fixture[key]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
        var reads = 0
        override suspend fun getChequeRecords(): List<ChequeRecord> { reads++; return tx.mapNotNull(ChequeRecordMapper::record) }
        override suspend fun getReplacementPayments(): List<ChequeReplacementPayment> = tx.mapNotNull(ChequeRecordMapper::replacement)
    }

    class Stored(val values: MutableMap<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }

    /** لوگوهای رسمی از همان اسکریپت WebView (`066-inline.js`) اگر در مسیر کاری آزمون باشد. */
    val logos = object : BankLogoRepository {
        private val map: Map<String, String> by lazy {
            listOf("src/main/assets/${BankLogoRepositoryImpl.ASSET_PATH}", "app/src/main/assets/${BankLogoRepositoryImpl.ASSET_PATH}")
                .map { File(it) }.firstOrNull { it.exists() }?.let { BankLogoRepositoryImpl.parse(it.readText()) } ?: emptyMap()
        }
        override suspend fun logo(shortName: String): ByteArray? = map[shortName]?.let(BankLogoRepositoryImpl::decode)
    }

    @Suppress("UNUSED_PARAMETER")
    fun useCase(repo: ChequePageRepository, stored: StoredValueRepository) = GetChequePageUseCase(repo, logos)
}
