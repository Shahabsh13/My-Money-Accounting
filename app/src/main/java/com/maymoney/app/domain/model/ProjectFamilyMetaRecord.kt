package com.maymoney.app.domain.model

/**
 * فرادادهٔ نمایشی یک پروژه/عضو خانواده (`hesabno:projectMeta`/`hesabno:familyMemberMeta`، نقشهٔ `نام → {icon, description}`).
 * [icon] و [description] متن `String(…)` مقدار truthy هستند یا null (مقدار falsy یا فرادادهٔ غیرشیء)، مثل `meta.icon ||` در 077.
 */
data class ProjectFamilyMetaRecord(
    val name: String,
    val icon: String?,
    val description: String?,
)
