package com.maymoney.app.domain.model

/** نوع انتخاب «خلاصه گزارش مالی» (`o.type` در `U9`): سرگروه کل، سرفصل معین (با زیرحساب‌ها) یا حساب تفصیلی. */
enum class FinancialSummarySelectionKind { TOP_GROUP, PARENT_CATEGORY, TAFSILI_ACCOUNT }
