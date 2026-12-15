package com.maymoney.app.domain.model

/** یک خانهٔ روز تقویم `ul`؛ [todayDot] نقطهٔ سبز زیر عدد (امروز و نه شروع/پایان، حتی درون بازه). */
data class ReportRangeDay(val day: Int, val dateKey: String, val kind: ReportRangeDayKind, val todayDot: Boolean)
