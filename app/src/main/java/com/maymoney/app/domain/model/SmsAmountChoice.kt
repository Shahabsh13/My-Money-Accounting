package com.maymoney.app.domain.model

/** عددی از متن پیامک نمونه که کاربر می‌تواند «مبلغ» بداند (B179): [raw] ارقام لاتین همان‌طور که در متن نرمال‌شده آمده، [value] مقدارش. */
data class SmsAmountChoice(val raw: String, val value: Long)
