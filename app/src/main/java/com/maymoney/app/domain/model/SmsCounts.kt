package com.maymoney.app.domain.model

/** شمارش سه ردیف کارت ثابت «پیامبانک» (`getSmsCounts`). */
data class SmsCounts(
    val inbox: Int,
    val pending: Int,
    val registered: Int,
)
