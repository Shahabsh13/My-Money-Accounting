package com.maymoney.app.ui.feature.addtransaction

/**
 * سرگروه درختی در انتخابگر: [childCount] همهٔ زیرمجموعه‌ها (برای «تفصیلی N» یا «(فاقد حساب تفصیلی)»)، [expanded] باز
 * بودن، [children] زیرمجموعه‌های دیدنی و [searching] اینکه متن جست‌وجو ناخالی است (برای پیام «زیرمجموعه‌ای مطابق
 * جستجو…»).
 */
class PickerParentUi(
    val item: PickerItemUi,
    val childCount: Int,
    val expanded: Boolean,
    val children: List<PickerItemUi>,
    val searching: Boolean,
)
