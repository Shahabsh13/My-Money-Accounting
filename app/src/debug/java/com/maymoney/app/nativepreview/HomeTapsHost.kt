package com.maymoney.app.nativepreview

import com.maymoney.app.ui.feature.home.HomeTaps
import com.maymoney.app.ui.feature.home.HomeViewModel

/**
 * لمس‌های خانه (۲۰۲۶-۱۲-۳۰): پنجرهٔ «موجودی نقد و بانک» و صورتحساب تمام‌صفحه روی خانه؛ لمس ردیف صورتحساب فرم ویرایش Native
 * (`onEditTransaction`) را باز می‌کند. در تابع جدا تا متد میزبان از سقف ۶۴KB دور بماند.
 */
internal fun homeTaps(vm: HomeViewModel, openEdit: (Int) -> Unit) = HomeTaps(
    openBalance = vm::openBalanceModal,
    closeBalance = vm::closeBalanceModal,
    balanceTab = vm::balanceTab,
    toggleIncludeCash = vm::toggleIncludeCash,
    openStatement = vm::openAccountStatement,
    closeStatement = vm::closeAccountStatement,
    statementSort = vm::toggleStatementSort,
    statementSummary = vm::toggleStatementSummary,
    statementRow = openEdit,
    openBreakdown = vm::openBreakdown,
    closeBreakdown = vm::closeBreakdown,
    breakdownTab = vm::breakdownTab,
    breakdownPeriod = vm::breakdownPeriod,
    breakdownRow = openEdit,
)
