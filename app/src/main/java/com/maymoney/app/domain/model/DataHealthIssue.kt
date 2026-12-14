package com.maymoney.app.domain.model

/** بخشی که در «بررسی سلامت داده‌ها» JSON نامعتبر دارد: کلید ذخیره و نام فارسی آن (همان فهرست 078). */
data class DataHealthIssue(
    val key: String,
    val name: String,
)
