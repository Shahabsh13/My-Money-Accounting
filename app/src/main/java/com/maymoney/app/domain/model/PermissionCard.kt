package com.maymoney.app.domain.model

/**
 * کارت یک دسترسی (`ub` + `B4`).
 *
 * @property criticalBadge نشان کهربایی (فقط برای دسترسی `isCritical`، یعنی «ضروری سیستم» حافظه)؛ وگرنه null.
 * @property whyNeeded متن «علت استفاده» جعبهٔ «توضیحات و دلیل نیاز به این دسترسی».
 * @property privacyNote متن «حریم خصوصی» همان جعبه.
 */
data class PermissionCard(
    val key: PermissionKey,
    val title: String,
    val subtitle: String,
    val granted: Boolean,
    val criticalBadge: String?,
    val whyNeeded: String,
    val privacyNote: String,
)
