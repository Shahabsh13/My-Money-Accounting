package com.maymoney.app.domain.model

/** خطاهای «ثبت» فرم بودجه (`C` در `Dq`): عنوان خالی پس از trim و سقف ≤ ۰. */
data class BudgetFormErrors(val title: Boolean, val limit: Boolean) {
    val any: Boolean get() = title || limit
}
