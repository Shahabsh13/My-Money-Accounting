package com.maymoney.app.ui.feature.home

/** ویجت امروز (`w9`): هر بخش null یعنی با `hesabno:homeWidgets` خاموش است. */
data class HomeTodayUi(
    val expenses: TodaySectionUi?,
    val incomes: TodaySectionUi?,
)
