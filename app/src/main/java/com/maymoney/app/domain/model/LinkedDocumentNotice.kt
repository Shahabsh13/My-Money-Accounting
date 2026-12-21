package com.maymoney.app.domain.model

/**
 * پنجرهٔ «این سند، سند پیوست دارد» / «این سند پرداخت جایگزین دارد» اسکریپت 201 (`showNotice`): ویرایش یا حذف سند اصلی تا وقتی سند
 * پیوست یا تسویه با حساب جایگزین دارد ممکن نیست.
 *
 * @property lines حداکثر پنج ردیف «برچسب #شماره» (`linkedLabel`)؛ [moreCount] تعداد اسناد بیشتر («و N سند مرتبط دیگر»).
 */
data class LinkedDocumentNotice(
    val title: String,
    val message: String,
    val lines: List<String>,
    val resolutionLine: String?,
    val moreCount: Int,
)
