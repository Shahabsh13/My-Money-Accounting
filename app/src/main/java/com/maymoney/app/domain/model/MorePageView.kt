package com.maymoney.app.domain.model

/**
 * محتوای فقط-خواندنی صفحهٔ «بیشتر و امکانات».
 *
 * @property version نسخهٔ برنامه با ارقام لاتین (`getAppVersionName()` یا «1.0.2»)؛ ارقام فارسی در لایهٔ نمایش.
 */
data class MorePageView(
    val profile: MoreProfileCard,
    val sections: List<MorePageSection>,
    val version: String,
)
