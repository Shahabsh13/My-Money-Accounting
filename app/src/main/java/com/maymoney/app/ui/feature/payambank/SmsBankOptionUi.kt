package com.maymoney.app.ui.feature.payambank

/** ردیف برگهٔ «انتخاب بانک» فرم الگو (`fs` با `smsBankMatches`): نام، نام کوتاه (کلید لوگو و کلمهٔ کلیدی پیش‌فرض)، رنگ زمینهٔ لوگو و تصویر. */
data class SmsBankOptionUi(
    val name: String,
    val shortName: String,
    val background: Long,
    val logo: ByteArray?,
    val selected: Boolean,
) {
    override fun equals(other: Any?): Boolean = other is SmsBankOptionUi && name == other.name && shortName == other.shortName &&
        background == other.background && selected == other.selected && (logo contentEquals other.logo)

    override fun hashCode(): Int = listOf(name, shortName, background, selected).hashCode() * 31 + (logo?.contentHashCode() ?: 0)
}
