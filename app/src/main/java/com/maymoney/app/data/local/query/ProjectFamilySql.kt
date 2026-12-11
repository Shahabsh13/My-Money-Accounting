package com.maymoney.app.data.local.query

/**
 * متن SQL نام‌های پروژه/عضو خانوادهٔ به‌کاررفته در اسناد برای صفحهٔ «مدیریت پروژه و خانواده» (بند ۴، `usedNames` در 077).
 * فقط مقدارهای متمایز ناخالی یک ستون خوانده می‌شود، نه کل اسناد. پاک‌سازی فاصله و مقایسه در `ProjectFamilyPageRules` است.
 */
object ProjectFamilySql {
    const val DOCUMENT_PROJECTS =
        "SELECT DISTINCT project FROM transactions WHERE project IS NOT NULL AND project <> '' ORDER BY project"

    const val DOCUMENT_FAMILY_MEMBERS =
        "SELECT DISTINCT familyMember FROM transactions WHERE familyMember IS NOT NULL AND familyMember <> '' ORDER BY familyMember"
}
