package com.maymoney.app.domain.model

/**
 * شیء `hesabno:homeWidgets` در حال ویرایش (فاز C، C-8b؛ `u` پنجرهٔ `jk` و `K` خانه در 067). [keys] ترتیب ویژگی‌ها همان ترتیب
 * شیء جاوااسکریپت (برای نوشتن)، [values] متن JSON خام هر مقدار جز `order` (کلید ناشناخته دست‌نخورده می‌ماند) و [order] رشته‌های
 * آرایهٔ `order` (null یعنی آرایه نیست؛ آن‌گاه متن خام آن، اگر باشد، در [values] می‌ماند).
 */
data class HomeWidgetDraft(
    val keys: List<String>,
    val values: Map<String, String>,
    val order: List<String>?,
)
