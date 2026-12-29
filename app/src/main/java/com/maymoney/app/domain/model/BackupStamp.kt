package com.maymoney.app.domain.model

/**
 * لحظهٔ یک نوشتن پشتیبان: [timestamp] `Date.now()`، [createdAt] `Zn()` (مثلاً «۸ دی ۱۴۰۵، ۱۳:۵۰»)، [shamsiDate] `Rt()` («1405/10/08»)
 * و [fileStamp] اجزای تهران نام فایل `Q$` («1405-10-08_13-50-07»).
 */
data class BackupStamp(val timestamp: Long, val createdAt: String, val shamsiDate: String, val fileStamp: String)
