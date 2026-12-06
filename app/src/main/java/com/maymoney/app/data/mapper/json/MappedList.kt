package com.maymoney.app.data.mapper.json

import kotlinx.serialization.json.JsonElement

/**
 * نتیجهٔ خواندن یک آرایهٔ JS: اقلامی که شیء نبودند (null، عدد، ...) جدا در [skipped] می‌مانند
 * تا مهاجرت آینده بی‌صدا داده را دور نریزد.
 */
data class MappedList<T>(val items: List<T>, val skipped: List<JsonElement>)
