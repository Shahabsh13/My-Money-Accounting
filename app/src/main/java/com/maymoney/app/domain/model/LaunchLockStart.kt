package com.maymoney.app.domain.model

/** نتیجهٔ باز شدن برنامه برای قفل شروع: [locked] صفحهٔ قفل، [biometric] دکمهٔ «بازگشایی با اثر انگشت». */
data class LaunchLockStart(val locked: Boolean, val biometric: Boolean)
