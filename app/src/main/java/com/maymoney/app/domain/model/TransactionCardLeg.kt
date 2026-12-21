package com.maymoney.app.domain.model

/** یک ردیف جعبهٔ «از:»/«به:» سند مرکب در کارت بازشده (`We.account`، `We.amount`). */
data class TransactionCardLeg(val account: String?, val amount: Long?)
