package com.maymoney.app.domain.model

/** مبالغ نوار «طلب و بدهی اشخاص»؛ null یعنی NaN در JS. */
data class ReceivablesPayables(
    val receivables: Long?,
    /** «بدهی و اقساط» = `totalPayables + totalRemainingInstallments`. */
    val payablesAndInstallments: Long?,
) {
    companion object {
        /** ترکیب بخش مانده‌ای ([HomeSummary]) و بخش چک/قسط ([HomeCards]) دقیقاً مثل `gk` و کامپوننت داشبورد. */
        fun of(summary: HomeSummary, cards: HomeCards): ReceivablesPayables {
            val receivables = cards.checkReceivables?.let { summary.personReceivables + it }
            val payables = cards.checkPayables?.let { summary.personPayables + it }
            val total = if (payables == null || cards.remainingInstallments == null) null else payables + cards.remainingInstallments
            return ReceivablesPayables(receivables, total)
        }
    }
}
