package com.maymoney.app.domain.model

/**
 * جمع یک ماه (`F`/`H`/`ke` در `V9`): درآمد و هزینه با [com.maymoney.app.domain.usecase.ledger.TransactionSplitter] (کارمزد
 * بانکی در هزینه، تصمیم ۶؛ چک لغوشده و رسید برگشت وجه با قاعدهٔ مالک)، [count] تعداد همهٔ اسناد ماه و [invalidCount] اسنادی که
 * مبلغ غیرعددی دارند و ۰ شمرده شدند (تصمیم ۴).
 */
data class ExpenseIncomeTotals(val income: Long, val expense: Long, val count: Int, val invalidCount: Int) {
    val net: Long get() = income - expense
}
