package com.maymoney.app.ui.feature.loans

import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.LoanPageRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.loans.GetLoanPageUseCase
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** دادهٔ مرجع ۵j (`loans/loans-reference.json`) با مخزن‌های جعلی فقط-خواندنی که هر نوشتن را می‌شمارند. */
object LoansTestData {
    val fixture: JsonObject by lazy {
        Json.parseToJsonElement(
            LoansTestData::class.java.getResourceAsStream("/loans/loans-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    val today: String get() = fixture["today"]!!.jsonPrimitive.content

    class Repo(private val empty: Boolean = false) : LoanPageRepository {
        var reads = 0
        override suspend fun getLoans(): List<Loan> {
            reads++
            if (empty) return emptyList()
            return fixture["loans"]!!.jsonArray.mapIndexed { i, o -> LoanJsonMapper.fromJson(o.jsonObject, i) }
        }
        override suspend fun getInstallments(): List<Installment> {
            if (empty) return emptyList()
            return fixture["installments"]!!.jsonArray.mapIndexed { i, o -> InstallmentJsonMapper.fromJson(o.jsonObject, i) }
        }
    }

    class Stored(val values: MutableMap<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }

    fun viewModel(theme: String? = null, empty: Boolean = false, currency: String = "rial"): Triple<LoansViewModel, Repo, Stored> {
        val values = mutableMapOf("hesabno:currency" to currency)
        if (theme != null) values["hesabno:theme"] = theme
        val stored = Stored(values)
        val repo = Repo(empty)
        return Triple(LoansViewModel(GetLoanPageUseCase(repo), stored) { today }, repo, stored)
    }
}
