package com.maymoney.app.domain.usecase.more

import com.maymoney.app.domain.model.MorePageView
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.UserProfileRepository

/**
 * محتوای فقط-خواندنی صفحهٔ «بیشتر» (۵g) از پایگاه دادهٔ Native: پروفایل (`user_profile`) و مقدار خام
 * `hesabno:last_backup_date` از `stored_values`. هیچ چیز نمی‌نویسد (برخلاف `m9` در WebView که `joinDate` پیش‌فرض را
 * ذخیره می‌کند). کار دیتابیس روی Dispatcher خود مخزن‌هاست.
 */
class GetMorePageUseCase(
    private val userProfiles: UserProfileRepository,
    private val storedValues: StoredValueRepository,
) {
    suspend operator fun invoke(appVersion: String?): MorePageView =
        MorePageRules.view(
            userProfiles.get(),
            storedValues.get(MorePageRules.KEY_LAST_BACKUP)?.rawValue,
            appVersion,
        )
}
