package com.maymoney.app.domain.model

/** نشان نوع (`Kt` در `Sq`) با برچسب فارسی و نوع JS. */
enum class LoanTypeBadge(val jsType: String, val label: String) {
    BANK_LOAN("bank_loan", "وام بانکی"),
    ORG_LOAN("org_loan", "وام سازمانی"),
    PERSONAL("personal", "قرض شخصی"),
    PURCHASE("purchase", "خرید اقساطی"),
    LOTTERY("lottery", "قرعه‌کشی خانگی"),
    OTHER_INSTALLMENT("other_installment", "سایر اقساط و متفرقه"),
    ;

    val isPurchase: Boolean get() = this == PURCHASE || this == LOTTERY || this == OTHER_INSTALLMENT

    companion object {
        fun of(type: String?): LoanTypeBadge? = entries.firstOrNull { it.jsType == type }
    }
}
