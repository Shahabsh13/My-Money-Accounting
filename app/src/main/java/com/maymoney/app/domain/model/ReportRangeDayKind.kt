package com.maymoney.app.domain.model

/** ظاهر یک روز تقویم `ul` به ترتیب اولویت کلاس‌ها: شروع، پایان، درون بازه، امروز، جمعه، عادی. */
enum class ReportRangeDayKind { START, END, IN_RANGE, TODAY, FRIDAY, PLAIN }
