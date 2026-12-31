package com.maymoney.app.domain.model

/** نتیجهٔ یک بار اجرای پشتیبان خودکار (برای Logcat و آزمون‌ها؛ هیچ پیامی به کاربر نشان داده نمی‌شود). */
enum class AutoBackupRunResult { WRITTEN, DISABLED, NOT_DUE, FIRST_RUN_PENDING, EMPTY_DATABASE, FAILED }
