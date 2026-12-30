package com.maymoney.app.ui.feature.home

import com.maymoney.app.domain.model.HomeBreakdownChip

/**
 * ردیف پنجرهٔ «هزینه‌ها و درآمدها» (`D9` + اسکریپت 152): [picture] شکلک سرفصل در کاشی ۳۰ (null و نه [compound] ⇒ نقطهٔ رنگی
 * `D9`)، [title]، مبلغ «- …»/«+ …»، [account] (null ⇒ پنهان) با لوگوی «بانک X» [accountLogo]، [date] بالای کارت در حالت
 * «ماهانه» ("" ⇒ پنهان)، کادر «توضیحات:» [description] و برچسب‌های پانویس [chips]. [footerElement] = پانویس در DOM هست
 * (حتی خالی و پنهان)، پس ردیف‌های پیش از آن فاصلهٔ `space-y-1` (۳٫۷۵) زیر خود دارند.
 */
data class HomeBreakdownRowUi(
    val position: Int,
    val title: String,
    val amountText: String,
    val picture: String?,
    val compound: Boolean,
    val account: String?,
    val accountLogo: ByteArray?,
    val date: String,
    val description: String,
    val chips: List<HomeBreakdownChip>,
    val footerElement: Boolean,
)
