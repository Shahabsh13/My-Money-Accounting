package com.maymoney.app.domain.model

/**
 * رنگ و آیکون یک ردیف تفکیک (`nq` در `067-inline.js`). [iconKey] نام آیکون lucide است
 * (مثلاً `house`، `utensils`، `tag`) و [color] رنگ hex.
 */
data class ReportCategoryMeta(val iconKey: String, val color: String)
