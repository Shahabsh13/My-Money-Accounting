package com.maymoney.app.domain.model

/**
 * کلید وضعیت کارت چک در اسکریپت‌های 138/140 (`data-hesabno-check-status-card` و `...-status-display`) که رنگ کارت و
 * متن «وضعیت چک: …» (CSS 235) را تعیین می‌کند.
 *
 * @property label متن `::after` در CSS 235.
 */
enum class ChequeStatusKey(val cssKey: String, val label: String) {
    IN_PROGRESS("in-progress", "در جریان"),
    PASSED("passed", "پاس‌شده"),
    BOUNCED("bounced", "برگشت خورده"),
    REFUNDED("refunded", "مسترد شده"),
    BANK_HOLD("bank-hold", "خوابیده در بانک"),
}
