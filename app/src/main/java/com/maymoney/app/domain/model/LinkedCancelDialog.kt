package com.maymoney.app.domain.model

/**
 * پنجرهٔ تأیید لغو سند وابسته (`showCancelDialog` اسکریپت 201): [title] «لغو اصلاحی؟»، [description] اثر لغو (و بازگشت چک اصلی به
 * «در جریان»)، [reference] «سند #N · مبلغ … ریال · پیوست به #M»، [confirm] «تأیید لغو اصلاحی».
 */
data class LinkedCancelDialog(val title: String, val description: String, val reference: String, val confirm: String)
