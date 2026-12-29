package com.maymoney.app.domain.usecase.fiscal

import com.maymoney.app.domain.model.FiscalCloseDecision
import com.maymoney.app.domain.model.FiscalCloseRequest
import com.maymoney.app.domain.model.FiscalReopenCheck
import com.maymoney.app.domain.model.FiscalWriteResult
import com.maymoney.app.domain.repository.FiscalYearWriteRepository

/**
 * نوشتن‌های صفحهٔ «سال مالی و دوره‌ها» (فاز C، C-9): «ثبت دوره مالی» (بخش ۱)، «بستن سال مالی» اتوماتیک/دستی و «بازگشایی» (بخش ۲،
 * [FiscalCloseRules]/[FiscalReopenRules] با B128–B137). هر کنش داده را تازه می‌خواند و فقط با طرح معتبر در یک تراکنش می‌نویسد؛ رد شدن
 * هیچ نمی‌نویسد. [now] = `Date.now()`/`__hesabnoNextId()`.
 */
class EditFiscalYearsUseCase(
    private val repository: FiscalYearWriteRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend fun addPeriod(title: String, startDate: String, endDate: String, notes: String, today: String): FiscalWriteResult {
        if (FiscalPeriodWriteRules.isBlankTitle(title)) return FiscalWriteResult.Refused(FiscalPeriodWriteRules.EMPTY_TITLE)
        val plan = FiscalPeriodWriteRules.plan(repository.periods(), title, startDate, endDate, notes, today, now())
            ?: return FiscalWriteResult.Refused(FiscalPeriodWriteRules.EMPTY_TITLE)
        repository.addPeriod(plan)
        return FiscalWriteResult.Saved(plan.toast)
    }

    /** «بستن و ایجاد دوره جدید» (`Oe`) یا «تایید و صدور اسناد» (`$e`)؛ رد ⇒ پیام با پیشوند `catch` همان کنش. */
    suspend fun close(request: FiscalCloseRequest, today: String): FiscalWriteResult {
        return when (val decision = FiscalCloseRules.plan(repository.closeSnapshot(), request, today, now())) {
            is FiscalCloseDecision.Refuse -> FiscalWriteResult.Refused(FiscalCloseRules.errorPrefix(request.mode) + decision.message)
            is FiscalCloseDecision.Close -> {
                repository.applyClose(decision.plan)
                FiscalWriteResult.Saved(decision.plan.toast)
            }
        }
    }

    /** نگهبان «بازگشایی» (B129) برای هر دورهٔ بسته، با کلید جای سطر در `fiscal_years`. */
    suspend fun reopenChecks(today: String): Map<Int, FiscalReopenCheck> {
        val snapshot = repository.closeSnapshot()
        return snapshot.periods.filter { it.isClosed }.associate { it.year.position to FiscalReopenRules.check(snapshot, it.year.position, today) }
    }

    /** «تایید بازگشایی» (`pe`) دورهٔ [position]؛ نگهبان دوباره سنجیده می‌شود. */
    suspend fun reopen(position: Int, today: String): FiscalWriteResult {
        val snapshot = repository.closeSnapshot()
        val check = FiscalReopenRules.check(snapshot, position, today)
        val plan = FiscalReopenRules.plan(snapshot, position, today)
        if (!check.allowed || plan == null) return FiscalWriteResult.Refused("خطا در بازگشایی: " + (check.message ?: FiscalReopenRules.NOT_CLOSED))
        repository.applyReopen(plan)
        return FiscalWriteResult.Saved(plan.toast)
    }
}
