package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.CatalogItem
import com.maymoney.app.domain.model.CatalogMeta
import com.maymoney.app.domain.model.ProjectFamilyCatalog
import com.maymoney.app.domain.model.ProjectFamilyTab

/**
 * نوشتن فهرست پروژه‌ها/اعضای خانواده در پایگاه پیش‌نمایش Native (`catalog_items`/`catalog_meta`؛ فاز C، C-7b). هرگز `kv_store`.
 */
interface ProjectFamilyWriteRepository {
    /** دادهٔ خام زبانه (فهرست، فراداده، نام‌های به‌کاررفته در اسناد). */
    suspend fun catalog(tab: ProjectFamilyTab): ProjectFamilyCatalog

    /**
     * جایگزینی اتمی فهرست و فرادادهٔ زبانه در یک تراکنش (`write` در 077): پروژه‌ها ⇒ `hesabno:projects` + `hesabno:projectMeta`؛
     * اعضا ⇒ `hesabno:familyMembers` و همان فهرست در کلید قدیمی `hesabno:family_members` + `hesabno:familyMemberMeta`.
     */
    suspend fun replace(tab: ProjectFamilyTab, items: List<CatalogItem>, meta: List<CatalogMeta>)
}
