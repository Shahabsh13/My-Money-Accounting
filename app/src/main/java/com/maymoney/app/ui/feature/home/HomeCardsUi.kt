package com.maymoney.app.ui.feature.home

/** متن‌های آمادهٔ کارت‌های ثابت «چک‌ها»/«پیامبانک» و نوار «طلب و بدهی اشخاص». */
data class HomeCardsUi(
    val checkNear: String,
    val checkOutgoing: String,
    val checkReceived: String,
    val smsInbox: String,
    val smsPending: String,
    val smsRegistered: String,
    val receivablesText: String,
    val payablesText: String,
)
