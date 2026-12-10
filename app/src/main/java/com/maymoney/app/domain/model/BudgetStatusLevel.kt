package com.maymoney.app.domain.model

/** سطح مصرف بودجه (`ae` در `Mq`): ≤۷۰٪، ≤۹۰٪، ≤۱۰۰٪ و بیشتر؛ [label] همان متن WebView. */
enum class BudgetStatusLevel(val label: String) {
    SAFE("ایمن و کنترل‌شده"),
    MANAGE("نیاز به مدیریت"),
    NEAR_LIMIT("نزدیک به سقف"),
    OVER("مازاد و بیش از بودجه!"),
}
