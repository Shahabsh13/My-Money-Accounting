package com.maymoney.app.domain.usecase

import com.maymoney.app.domain.model.AccountStatement
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.AccountContext
import com.maymoney.app.domain.usecase.ledger.AccountStatementCalculator
import com.maymoney.app.domain.usecase.ledger.JsText
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * صورت‌حساب (دفتر معین) یک حساب با مانده‌ی روان و برش بازه — معادل `reporting.statement`.
 *
 * فقط اسنادی از دیتابیس خوانده می‌شوند که ممکن است حساب را لمس کنند: نام‌های خام اسناد که `nameKey`
 * آن‌ها در مجموعهٔ نام حساب (خود + نوادگان) است، به‌علاوهٔ سندهای چکی برای حساب‌های اسناد دریافتنی/پرداختنی
 * و سندهای کارمزددار برای حساب‌های کارمزد. بقیهٔ اسناد اثری ندارند، پس نتیجه با مرجع خالص یکی است.
 */
class GetAccountStatementUseCase(
    private val accounts: LedgerAccountsSource,
    private val ledgerRepository: LedgerRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    /** [ref]: شناسه یا نام حساب؛ [from]/[to]: تاریخ شمسی (خالی = بدون مرز). null اگر حسابی پیدا نشود. */
    suspend operator fun invoke(ref: LegacyId, from: String? = null, to: String? = null): AccountStatement? {
        val list = accounts.accounts()
        val target = AccountStatementCalculator.findTarget(list, ref)
        if (target == -1) return null
        val context = AccountContext.buildAll(list)[target]
        val rawNames = ledgerRepository.referencedNames().filter { context.names.contains(JsText.nameKey(it)) }
        val includeChecks = (context.isLiquid && context.receivableDocuments) || (context.group == "liability" && context.payableDocuments)
        val includeFees = context.group == "expense" && context.feeAccountTouched
        val documents = ledgerRepository.documentsReferencing(rawNames, includeChecks, includeFees)
        return withContext(dispatcher) { AccountStatementCalculator.statement(list, documents, ref, from, to) }
    }
}
