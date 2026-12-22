package com.maymoney.app.ui.feature.addtransaction

/**
 * فرم «ثبت سند اصلاحی» (فاز C، C-2؛ `Te` + اسکریپت 133): [reversalBadge] «عطف به سند #N»، [noticeText] متن جعبهٔ «سند اصلاحی»، زبانه‌های
 * «اصلاح سند»/«برگشت وجه» ([showTabs] جز انتقال؛ [correctionEnabled] B62، [refundEnabled] B61)، [refundMode] حالت فعال، [locked] فیلدهای
 * فرم در حالت «اصلاح سند» فقط‌خواندنی (`opacity .62`)؛ پنل برگشت وجه: [referenceText]، [amountText]، [remainingText]، [accountName]،
 * [accountPicture]، [description]، [error].
 */
data class CorrectionFormUi(
    val reversalBadge: String,
    val noticeText: String,
    val showTabs: Boolean,
    val correctionEnabled: Boolean,
    val refundEnabled: Boolean,
    val refundMode: Boolean,
    val locked: Boolean,
    val referenceText: String = "",
    val amountText: String = "",
    val remainingText: String = "",
    val accountName: String = "",
    val accountPicture: String? = null,
    val description: String = "",
    val error: String? = null,
)
