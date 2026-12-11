package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.maymoney.app.data.local.query.ProjectFamilySql

/** خواندن فقط-خواندنی نام‌های پروژه/عضو به‌کاررفته در جدول `transactions` (بند ۴). بدون تغییر شِما. */
@Dao
interface ProjectFamilyDao {
    @Query(ProjectFamilySql.DOCUMENT_PROJECTS)
    suspend fun documentProjects(): List<String>

    @Query(ProjectFamilySql.DOCUMENT_FAMILY_MEMBERS)
    suspend fun documentFamilyMembers(): List<String>
}
