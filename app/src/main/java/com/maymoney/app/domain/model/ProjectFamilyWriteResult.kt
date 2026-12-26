package com.maymoney.app.domain.model

/** نتیجهٔ «save-modal» یا «delete» در 077. */
sealed interface ProjectFamilyWriteResult {
    /** نوشته شد؛ [items]/[meta] همهٔ فهرست و فرادادهٔ زبانه پس از تغییر؛ [status] پیام صفحه (`state.status`). */
    data class Saved(val items: List<CatalogItem>, val meta: List<CatalogMeta>, val status: String) : ProjectFamilyWriteResult

    /** رد شد بی هیچ نوشتن؛ [message] خطای پنجره (ذخیره) یا پیام صفحه (حذف). */
    data class Refused(val message: String) : ProjectFamilyWriteResult
}
