package com.maymoney.app.domain.model

/**
 * فرادادهٔ نمایشی یک پروژه/عضو خانواده (از `hesabno:projectMeta` یا `hesabno:familyMemberMeta`).
 *
 * @property valueJson وقتی مقدار این نام شیء نبوده، JSON خامش.
 */
data class CatalogMeta(
    val sourceKey: String,
    val position: Int,
    val name: String,
    val icon: String?,
    val description: String?,
    val valueJson: String?,
    val extraJson: String?,
)
