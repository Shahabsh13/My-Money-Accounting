package com.maymoney.app.domain.model

/** چه چیزی پشتیبان خودکار را آغاز کرد: کار روزانهٔ زمان‌بندی‌شده یا باز شدن برنامه (پشتیبان جایگزین وقتی کار روزانه اجرا نشده است). */
enum class AutoBackupTrigger { DAILY_WORK, APP_OPEN }
