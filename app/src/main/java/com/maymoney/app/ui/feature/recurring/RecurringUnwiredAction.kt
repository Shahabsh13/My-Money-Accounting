package com.maymoney.app.ui.feature.recurring

/**
 * دکمه‌های نوشتن صفحهٔ «دوره‌ای و میانبرهای سریع» که هنوز وصل نیستند (فقط ظاهر؛ ممیزی بند ۳-۲). لمس فقط این رویداد را می‌دهد
 * و هیچ نوشتنی نیست.
 */
enum class RecurringUnwiredAction {
    ADD_RULE, REGISTER, TOGGLE_RULE, EDIT_RULE, DELETE_RULE,
    ADD_SHORTCUT, TOGGLE_SHORTCUT, MOVE_UP, MOVE_DOWN, EDIT_SHORTCUT, DELETE_SHORTCUT,
}
