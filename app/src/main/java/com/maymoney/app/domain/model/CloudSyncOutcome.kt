package com.maymoney.app.domain.model

/** N20: نتیجهٔ یک همگام‌سازی. [NETWORK_ERROR] تنها حالتی است که کار پس‌زمینه با تأخیر فزاینده دوباره تلاش می‌کند. */
enum class CloudSyncOutcome { UPLOADED, UNCHANGED, NOT_LINKED, FIRST_RUN_PENDING, EMPTY_DATABASE, NEEDS_SIGN_IN, NETWORK_ERROR, UNAVAILABLE, FAILED }
