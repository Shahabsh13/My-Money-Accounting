package com.maymoney.app.domain.model

/** نتیجهٔ لمس سنجاق (`C` صفحه، `_e` انتخابگر): سنجاق شد، برداشته شد، یا سقف ۱۵ (هیچ نوشتن). */
enum class AccountPinOutcome { PINNED, UNPINNED, LIMIT }
