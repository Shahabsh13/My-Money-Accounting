package com.maymoney.app.domain.model

/**
 * مقدار خام یک کلید localStorage که مدل اختصاصی ندارد (مثلاً `hesabno:active_fiscal_year_id`).
 * رشته دقیقاً همان مقدار ذخیره‌شده است.
 */
data class StoredValue(val storageKey: String, val rawValue: String)
