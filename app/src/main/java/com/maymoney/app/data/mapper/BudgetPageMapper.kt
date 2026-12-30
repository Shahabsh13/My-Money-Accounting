package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.BudgetEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Budget
import com.maymoney.app.domain.model.BudgetRecord
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * نگاشت فقط-خواندنی بودجه به [BudgetRecord] صفحهٔ «بودجه‌بندی هوشمند» (۵k). فرم WebView `periodYear`/`periodMonth` را
 * **رشته** ذخیره می‌کند؛ نگاشت بی‌اتلاف مرحلهٔ ۲ رشته را (چون ستون عددی است) در `extraJson` نگه می‌دارد، پس این‌جا
 * از همان‌جا خوانده می‌شود. مقدار عددی ستون (پشتیبان یا ویرایش دستی) هم به رشته خوانده می‌شود تا اصلاح Native
 * «دورهٔ عددی» (`BudgetPageRules.visible`) آن را ببیند؛ WebView با `===` رشته‌ای آن را هرگز نشان نمی‌داد.
 */
object BudgetPageMapper {
    /** B156: با شناسهٔ پیوند سرفصل دسته (`categoryId`) برای شمردن مصرف با شناسه. */
    fun record(entity: BudgetEntity): BudgetRecord = record(entity.toDomain()).copy(categoryId = entity.categoryId)

    fun record(budget: Budget): BudgetRecord {
        val extra = budget.extraJson?.takeIf { it.isNotBlank() }
            ?.let { runCatching { LegacyJson.parseToJsonElement(it) }.getOrNull() as? JsonObject }
        fun text(key: String): String? = (extra?.get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content
        return BudgetRecord(
            position = budget.position,
            id = budget.id,
            title = budget.title,
            category = budget.category,
            period = budget.period,
            periodYear = text("periodYear") ?: budget.periodYear?.toString(),
            periodMonth = text("periodMonth") ?: budget.periodMonth?.toString(),
            limitAmount = budget.limitAmount,
            rollover = budget.rollover == true,
            alertThresholdPercent = budget.alertThresholdPercent,
        )
    }
}
