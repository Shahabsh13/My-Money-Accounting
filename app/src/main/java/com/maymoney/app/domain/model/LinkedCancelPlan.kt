package com.maymoney.app.domain.model

/** لغو سند وابستهٔ [childPosition] و پاک‌سازی اسناد اصلی آن ([parents]) در یک تراکنش. */
data class LinkedCancelPlan(val childPosition: Int, val parents: List<LinkedCancelParentChange>)
