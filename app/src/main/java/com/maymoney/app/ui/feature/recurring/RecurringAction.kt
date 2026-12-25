package com.maymoney.app.ui.feature.recurring

/**
 * دکمه‌های نوشتن صفحهٔ «دوره‌ای و میانبرهای سریع» (فاز C، C-7: همه وصل‌اند؛ پیش‌تر `RecurringUnwiredAction`). کارت/ردیف آن‌ها را با
 * جای قلم در آرایهٔ اصلی می‌فرستد (سربرگ‌ها و خانهٔ خالی با -۱).
 */
enum class RecurringAction {
    ADD_RULE, REGISTER, TOGGLE_RULE, EDIT_RULE, DELETE_RULE,
    ADD_SHORTCUT, TOGGLE_SHORTCUT, MOVE_UP, MOVE_DOWN, EDIT_SHORTCUT, DELETE_SHORTCUT,
}
