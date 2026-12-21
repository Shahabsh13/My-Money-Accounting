package com.maymoney.app.domain.model

/** نتیجهٔ «بله، حذف شود» فرم ویرایش سند. */
sealed interface TransactionDeleteResult {
    /** سند [documentKey] (`documentNumber || id`) حذف شد. */
    data class Deleted(val documentKey: LegacyId?) : TransactionDeleteResult

    /** قفل 201: سند پیوست دارد؛ چیزی حذف نشد. */
    data class Locked(val notice: LinkedDocumentNotice) : TransactionDeleteResult

    data object Missing : TransactionDeleteResult
}
