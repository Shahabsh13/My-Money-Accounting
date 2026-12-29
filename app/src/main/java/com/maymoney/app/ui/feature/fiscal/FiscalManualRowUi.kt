package com.maymoney.app.ui.feature.fiscal

/** ردیف گام ۳ «بستن دستی» (`Te.permanentAccounts`): نام، `Ot(String(Math.abs(endingBalance)))` + «ریال» و لوگوی بانک (069) در صورت وجود. */
data class FiscalManualRowUi(val name: String, val amountText: String, val logo: ByteArray?)
