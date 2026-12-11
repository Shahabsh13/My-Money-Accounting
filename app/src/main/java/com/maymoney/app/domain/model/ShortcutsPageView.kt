package com.maymoney.app.domain.model

/** نمای صفحهٔ «مدیریت میانبرها» (`P9`): همهٔ میانبرها (فعال و غیرفعال) به ترتیب اصلی؛ خالی یعنی جعبهٔ «میانبری تعریف نشده است». */
data class ShortcutsPageView(val rows: List<ShortcutRow>)
