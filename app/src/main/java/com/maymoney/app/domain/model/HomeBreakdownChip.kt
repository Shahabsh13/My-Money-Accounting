package com.maymoney.app.domain.model

/**
 * یک برچسب پانویس ردیف پنجرهٔ «هزینه‌ها و درآمدها» (اسکریپت 152 `syncMetadataFooter`): [kind] یکی از `compound`
 * («سند مرکب»)، `project` (نام پروژه با نماد پوشه، تراشهٔ خود `D9`)، `reversal` («اصلاحیه · عطف به #…»)، `family`
 * («عضو خانواده: …»)، `check` («چک: …») و `reversed` («اصلاح‌شده»)، به همان ترتیبی که WebView می‌چیند.
 */
data class HomeBreakdownChip(val kind: String, val text: String)
