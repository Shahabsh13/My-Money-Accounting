package com.maymoney.app.domain.model

/** یک بانک از فهرست `fs` هسته: نام کامل، نام کوتاه (کلید لوگو) و رنگ زمینهٔ لوگو (ARGB). */
data class BankInfo(
    val name: String,
    val shortName: String,
    val background: Long,
)
