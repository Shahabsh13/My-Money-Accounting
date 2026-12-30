package com.maymoney.app.domain.model

/**
 * B156 — شناسه‌های سرفصل پیوندخوردهٔ یک سند ([Transaction]) کنار نام‌هایش (ستون‌های B155 در `transactions`/`transaction_legs`). null =
 * پیوند ندارد و تطبیق با نام است. [sourceLegIds]/[destinationLegIds] هم‌ردیف اقلام تفکیک‌شدهٔ `compoundSources`/`compoundDestinations`
 * (به ترتیب `position`)؛ برای سند نامنظم یا سندی که از JSON پشتیبان آمده خالی است. هرگز در JSON پشتیبان نوشته نمی‌شود.
 */
data class DocumentAccountLinks(
    val accountId: String? = null,
    val destinationAccountId: String? = null,
    val categoryId: String? = null,
    val feeAccountId: String? = null,
    val checkLinkedBankId: String? = null,
    val sourceLegIds: List<String?> = emptyList(),
    val destinationLegIds: List<String?> = emptyList(),
) {
    companion object {
        /** بی هیچ پیوند (سند JSON پشتیبان، سند تازهٔ فرم پیش از نوشتن). */
        val NONE = DocumentAccountLinks()
    }
}
