package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.HomeWidgetsMapper
import com.maymoney.app.domain.model.HomeWidgetDraft
import com.maymoney.app.domain.repository.HomeDisplayWriteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ترجیح‌های نمایشی خانه (فاز C، C-8b) در `stored_values` پایگاه پیش‌نمایش Native: `hesabno:homeWidgets` و `hesabno:theme`.
 * هرگز `kv_store` و هرگز `hesabno:currency`.
 */
class HomeDisplayWriteRepositoryImpl(
    private val dao: StoredValueDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : HomeDisplayWriteRepository {
    override suspend fun getHomeWidgets(): HomeWidgetDraft? = withContext(io) { HomeWidgetsMapper.parse(dao.get(KEY_HOME_WIDGETS)?.rawValue) }

    override suspend fun saveHomeWidgets(draft: HomeWidgetDraft) = withContext(io) {
        dao.upsert(StoredValueEntity(KEY_HOME_WIDGETS, HomeWidgetsMapper.write(draft)))
    }

    override suspend fun getTheme(): String? = withContext(io) { dao.get(KEY_THEME)?.rawValue }

    override suspend fun saveTheme(theme: String) = withContext(io) { dao.upsert(StoredValueEntity(KEY_THEME, theme)) }

    companion object {
        const val KEY_HOME_WIDGETS = "hesabno:homeWidgets"
        const val KEY_THEME = "hesabno:theme"
    }
}
