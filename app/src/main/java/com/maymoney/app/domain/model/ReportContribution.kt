package com.maymoney.app.domain.model

/**
 * سهم یک سند از یک ردیف تفکیک گزارش ساده (`add(name, amount)` در `ze` از `rq`). [name] همان کلید نرمال ردیف است (trim و
 * «سایر هزینه‌ها/درآمدها» برای نام خالی). [invalidAmount] یعنی مبلغ سند غیرعددی بود و صفر شمرده شد (تصمیم صاحب پروژه ۴):
 * سهم صفر با این پرچم فقط برای فهرست «ریز سرفصل» است و در جمع‌ها اثری ندارد.
 */
data class ReportContribution(val name: String, val amount: Long, val invalidAmount: Boolean = false)
