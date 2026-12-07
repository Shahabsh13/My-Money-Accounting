package com.maymoney.app.domain.model

/**
 * برش نمودار دایره‌ای دسته‌ها (`N9`): سرفصل هسته (`bg`) با درصد گرد و تصویر اسکریپت 191.
 * [picture] تصویر سرفصل یافته‌شده یا null (یعنی «💰»/«🧾»)؛ [loanLogo] نام شامل «وام/تسهیلات».
 */
data class DonutSlice(
    val name: String,
    val amount: Long,
    val percent: Long?,
    val picture: String?,
    val loanLogo: Boolean,
)
