package com.maymoney.app.domain.model

/** پیامد یک نوشتن «سال مالی و دوره‌ها» (فاز C، C-9): [Saved] نوشته شد، [Refused] هیچ نوشتنی (فقط پیام). */
sealed interface FiscalWriteResult {
    val toast: String

    data class Saved(override val toast: String) : FiscalWriteResult

    data class Refused(override val toast: String) : FiscalWriteResult
}
