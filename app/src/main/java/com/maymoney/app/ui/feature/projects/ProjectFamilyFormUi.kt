package com.maymoney.app.ui.feature.projects

/**
 * پنجرهٔ «افزودن/ویرایش پروژه|عضو خانواده» (`renderModal` در 077)؛ همهٔ متن‌ها از قواعد دامنه. [name] و [description] متن فعلی
 * ورودی‌ها هستند (B113: با لمس آیکون یا ذخیرهٔ ناموفق پاک نمی‌شوند).
 */
data class ProjectFamilyFormUi(
    val title: String,
    val nameLabel: String,
    val name: String,
    val namePlaceholder: String,
    val iconLabel: String,
    val icons: List<String>,
    val icon: String,
    val descriptionLabel: String,
    val description: String,
    val descriptionPlaceholder: String,
    val error: String,
    val submit: String,
    val close: String,
)
