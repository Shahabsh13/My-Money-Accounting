package com.maymoney.app.ui.feature.onboarding

import com.maymoney.app.domain.model.PermissionKey

/** یک ردیف گام «دسترسی‌های برنامه» (`permDefs`): عنوان، دلیل و وضعیت فعلی (`readCurrentPermsState`). */
data class OnboardingPermissionUi(val key: PermissionKey, val title: String, val reason: String, val granted: Boolean)
