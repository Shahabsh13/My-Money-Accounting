package com.maymoney.app.domain.model

/**
 * چکِ ثبت‌شده داخل یک سند (کلید `check` در تراکنش).
 * وضعیت (`status`) در قواعد مانده اثر دارد؛ این مدل فقط آن را نگه می‌دارد و تفسیر نمی‌کند.
 */
data class EmbeddedCheck(
    val number: String?,
    val sayadiId: String?,
    val dueDate: String?,
    val bank: String?,
    val linkedBank: String?,
    val status: String?,
    val debtCanceled: Boolean?,
    /** کلیدهای دیگر شیء چک، به‌صورت JSON. */
    val extraJson: String?,
)
