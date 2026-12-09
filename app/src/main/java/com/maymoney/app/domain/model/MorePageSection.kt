package com.maymoney.app.domain.model

/** یک گروه صفحهٔ «بیشتر» با سرتیتر اسکریپت 078 (`hesabno-more-category-heading`) و گزینه‌هایش به ترتیب. */
data class MorePageSection(
    val heading: String,
    val items: List<MorePageItem>,
)
