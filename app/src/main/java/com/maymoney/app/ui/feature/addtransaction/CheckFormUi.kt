package com.maymoney.app.ui.feature.addtransaction

/**
 * بخش «مشخصات چک صیادی» فرم سند (فاز C، برش C-4b؛ شاخهٔ `zt` در `Vq`). [chip] نشان سربرگ («چک صادرشده (پرداختی)»؛ برای چک دریافتی
 * 096 آن را برمی‌دارد)، [systemName]/[systemPicture] جعبهٔ حساب واسط ردیف دوم («اسناد دریافتنی/پرداختنی»، `Kt`)، [statusLabel] وضعیت
 * (`$q`)، [cleared] شاخهٔ «وصول شده» (فقط سند موجود؛ فرم تازه همیشه «در جریان»)، [dueBadge]/[dueLabel] نشان و ردیف سررسید، [number]،
 * [sayadiId]، [issuerBank] (چک دریافتی) و [checkBankName]/[checkBankPicture] حساب بانکی صاحب دسته‌چک (چک پرداختی).
 */
data class CheckFormUi(
    val chip: String? = null,
    val systemName: String = "",
    val systemPicture: String = "",
    /** زیرعنوان جعبهٔ حساب واسط: فقط چک دریافتی آن را نشان می‌دهد («حساب واسط تا زمان وصول یا پاس‌شدن»؛ در پرداختی پنهان است). */
    val systemHint: String? = null,
    val statusLabel: String = "در جریان",
    val cleared: Boolean = false,
    val dueBadge: String = "",
    val dueLabel: String = "",
    val number: String = "",
    val sayadiId: String = "",
    val issuerBank: String = "",
    val checkBankName: String? = null,
    val checkBankPicture: String? = null,
) {
    companion object {
        const val SYSTEM_HINT = "حساب واسط تا زمان وصول یا پاس‌شدن"
    }
}
