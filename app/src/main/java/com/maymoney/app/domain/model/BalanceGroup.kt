package com.maymoney.app.domain.model

/**
 * کارت یک سرفصل «گزارش مانده ها» (`tU`، بند 9-5): [key] `expense` | `income` | `bank` | `cash` | `debtors` | `creditors` | `asset` |
 * `liability` | `equity`، کد کدینگ، عنوان، مبلغ و [invalidAmount] وقتی سندی با مبلغ غیرعددی در آن اثر داشت (تصمیم ۴).
 */
data class BalanceGroup(val key: String, val code: String, val title: String, val amount: Long, val invalidAmount: Boolean)
