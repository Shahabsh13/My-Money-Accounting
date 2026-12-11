package com.maymoney.app.ui.feature.recurring

import com.maymoney.app.domain.model.RecurringCard

/**
 * کارت قاعدهٔ دوره‌ای آمادهٔ رسم: [amountText] = علامت + « » + `Ze(amount)` (جداکنندهٔ تنظیمات و برچسب ارز) و [bankLogo] تصویر
 * لوگوی رسمی وقتی متن حساب «بانک X» است (069).
 */
class RecurringCardUi(val card: RecurringCard, val amountText: String, val bankLogo: ByteArray?)
