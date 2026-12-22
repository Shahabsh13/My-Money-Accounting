package com.maymoney.app.ui.feature.accounts

/**
 * فرم «تعریف/ویرایش حساب» (`wk`) برای Compose: عنوان، نشان گروه › سرگروه و «کد: X»، و کادرهای فرم ساده یا بانکی با حلقه‌های
 * خطا (`_as`) و کادر صورتی خطای بانک. متن‌ها آمادهٔ نمایش‌اند (ارقام فارسی شمارنده‌ها؛ مانده با جداکنندهٔ `en-US`).
 */
data class AccountFormUiState(
    val title: String,
    val bank: Boolean,
    val groupLabel: String,
    val parentName: String?,
    val codeText: String,
    val nameLabel: String,
    val namePlaceholder: String,
    val name: String,
    val nameCount: String,
    val nameInvalid: Boolean,
    val picture: String,
    val description: String,
    val iconCategory: String,
    val error: String? = null,
    val bankName: String? = null,
    val bankBackground: Long? = null,
    val bankLogo: ByteArray? = null,
    val bankInvalid: Boolean = false,
    val accountNumber: String = "",
    val accountDigits: String? = null,
    val accountInvalid: Boolean = false,
    val customTitle: String = "",
    val titleCount: String? = null,
    val branch: String = "",
    val cardNumber: String = "",
    val cardCount: String? = null,
    val sheba: String = "",
    val balanceText: String = "",
    val submitLabel: String,
)
