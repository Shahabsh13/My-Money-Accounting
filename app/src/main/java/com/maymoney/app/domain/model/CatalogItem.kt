package com.maymoney.app.domain.model

/**
 * یک قلم از فهرست پروژه‌ها یا اعضای خانواده. در JS این فهرست‌ها آرایهٔ نام‌اند.
 *
 * @property sourceKey `hesabno:projects`، `hesabno:familyMembers` یا کلید قدیمی `hesabno:family_members`.
 * @property name نام، اگر قلم رشته بوده است.
 * @property valueJson مقدار خام JSON، اگر قلم رشته نبوده است.
 */
data class CatalogItem(
    val sourceKey: String,
    val position: Int,
    val name: String?,
    val valueJson: String?,
)
