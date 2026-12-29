package com.maymoney.app.domain.model

/** حالت صفحه‌کلید قفل پس از یک لمس (`hnHandlePinDigit`): رقم‌های واردشده، خطا و باز شدن قفل. */
data class LaunchLockPress(val entered: String, val error: Boolean, val unlocked: Boolean)
