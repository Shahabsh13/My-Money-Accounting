package com.maymoney.app.domain.model

/** یک خطای اعتبارسنجی فرم ثبت سند (`nt` در WebView): [field] همان کلید JS و [message] همان متن. */
data class TransactionDraftError(val field: String, val message: String)
