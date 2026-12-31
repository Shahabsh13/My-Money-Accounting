package com.maymoney.app.ui.feature.payambank

/** N29: یک حساب در برگهٔ «کدوم حساب؟»: نام، ماندهٔ کوچک (رقم فارسی) و شمارهٔ کارت/حساب کوتاه (اگر هست). */
data class SmsAccountOptionUi(val index: Int, val name: String, val balanceText: String?, val numberText: String?)
