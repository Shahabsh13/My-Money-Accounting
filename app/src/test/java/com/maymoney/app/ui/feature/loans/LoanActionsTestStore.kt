package com.maymoney.app.ui.feature.loans

import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.data.mapper.LoanWriteMapper
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.LoanWritePlan
import com.maymoney.app.domain.model.LoanWriteSnapshot
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.LoanPageRepository
import com.maymoney.app.domain.repository.LoanWriteRepository
import com.maymoney.app.domain.usecase.loans.EditLoansUseCase
import com.maymoney.app.domain.usecase.loans.GetLoanPageUseCase
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * انبار درون‌حافظه‌ای صفحهٔ وام‌ها برای آزمون‌های کنش C-5: دادهٔ مرجع ۵j (`loans/loans-reference.json`) + اسناد داده‌شده؛ خواندن صفحه
 * و نوشتن کنش‌ها روی همان آرایه‌ها (مثل [com.maymoney.app.data.repository.LoanWriteRepositoryImpl]).
 */
class LoanActionsTestStore(var transactions: MutableList<Transaction> = mutableListOf()) : LoanPageRepository, LoanWriteRepository {
    var loans: List<Loan> = LoansTestData.fixture["loans"]!!.jsonArray.mapIndexed { i, o -> LoanJsonMapper.fromJson(o.jsonObject, i) }
    var installments: List<Installment> =
        LoansTestData.fixture["installments"]!!.jsonArray.mapIndexed { i, o -> InstallmentJsonMapper.fromJson(o.jsonObject, i) }
    var applied = 0

    override suspend fun getLoans(): List<Loan> = loans
    override suspend fun getInstallments(): List<Installment> = installments

    override suspend fun load() = LoanWriteSnapshot(loans, installments, transactions.mapIndexed { i, t -> LoanWriteMapper.ref(t.copy(position = i)) })

    override suspend fun apply(plan: LoanWritePlan) {
        applied++
        loans = plan.loans
        installments = plan.installments
        plan.removeDocuments.sortedDescending().forEach { transactions.removeAt(it) }
        plan.newDocuments.forEach { transactions.add(0, LoanWriteMapper.transaction(it, 0)) }
        transactions = transactions.mapIndexed { i, t -> t.copy(position = i) }.toMutableList()
    }

    companion object {
        private fun account(position: Int, group: String, name: String) = PickerAccount(
            Account("hesabno:accounts_v5", position, LegacyId("${100 + position}", true), group, null, name, null, null, true, null, null, null, null, null, null),
            explicitRoot = false, description = null, bankLogo = null,
        )

        val accounts = listOf(account(0, "expense", "خوراک"), account(1, "bank", "بانک ملی"), account(2, "cash", "صندوق"))

        fun viewModel(
            store: LoanActionsTestStore = LoanActionsTestStore(),
            theme: String? = null,
            fiscalEnd: String = "",
            pickerAccounts: List<PickerAccount> = accounts,
        ): LoansViewModel {
            val values = mutableMapOf("hesabno:currency" to "rial")
            if (theme != null) values["hesabno:theme"] = theme
            val edit = EditLoansUseCase(store, { fiscalEnd }, { 1_796_977_805_000L })
            return LoansViewModel(GetLoanPageUseCase(store), LoansTestData.Stored(values), edit, { pickerAccounts }) { LoansTestData.today }
        }
    }
}
