package com.maymoney.app.ui.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.ProfileForm
import com.maymoney.app.domain.model.ProfilePageView
import com.maymoney.app.domain.model.ProfileSavePlan
import com.maymoney.app.domain.usecase.profile.EditProfileUseCase
import com.maymoney.app.domain.usecase.profile.ProfileAvatarColors
import com.maymoney.app.domain.usecase.profile.ProfilePageRules
import com.maymoney.app.domain.usecase.profile.ProfileSaveRules
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ «ویرایش پروفایل» (بند ۸-۲، `Gq`) در فاز A. نمای آغازین را با [getProfilePage] (همان `GetProfilePageUseCase.invoke` با
 * امروز تهران [today]، `yyyy/MM/dd`) فقط-خواندنی می‌گیرد؛ نام، نام خانوادگی، موبایل، ایمیل، شکلک و رنگ فقط در حافظه عوض می‌شوند و
 * سربرگ زنده است. «ذخیره و تأیید» فقط اعتبارسنجی می‌کند (نام + قاعدهٔ موبایل 217 + بررسی سبک ایمیل؛ تصمیم‌های ۳ و ۵): نامعتبر ⇒
 * حلقهٔ صورتی روی همهٔ فیلدهای نامعتبر و پیام اولین خطا؛ معتبر ⇒ هیچ (بی پیام و بی نوشتن). کپی کد کاربر با [copyToClipboard]؛
 * پیام موفقیت و ✓ فقط وقتی کپی واقعاً موفق بود (B9، تصمیم ۴)، وگرنه «کد: …» (همان `catch` WebView). هیچ چیز نمی‌نویسد و
 * `hesabno:currency` را نمی‌خواند.
 *
 * فاز C (C-8c، قاعدهٔ مالک (د) بند ۸): با [edit] ذخیرهٔ معتبر فقط کلیدهای تغییرکرده را در `user_profile` پایگاه پیش‌نمایش می‌نویسد
 * (`joinDate` خالی/قدیمی یک بار با همان تاریخ نمایش‌داده‌شده، تصمیم ۷) و [ProfileUiState.saved] را می‌دهد تا میزبان پیام
 * «مشخصات حساب کاربری و آواتار با موفقیت ذخیره شد ✨» را سراسری نشان دهد و صفحه را ببندد. بی [edit] (آزمون‌های بند ۸) مثل فاز A.
 */
class ProfileViewModel(
    private val getProfilePage: suspend (today: String) -> ProfilePageView,
    private val today: () -> String,
    private val copyToClipboard: (String) -> Boolean,
    private val edit: EditProfileUseCase? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private var view: ProfilePageView? = null
    private var form: ProfileForm? = null
    private var openedToday: String = ""
    private var savedSeq = 0L
    private var saving = false
    private var toastSeq = 0L
    private var toastJob: Job? = null
    private var copiedJob: Job? = null

    init {
        refresh()
    }

    /** باز شدن از «بیشتر» یا سربرگ خانه: فرم تازه از پایگاه داده (ویرایش‌های قبلی ذخیره نشده بودند)، انتخابگر بسته. */
    fun open() {
        toastJob?.cancel()
        copiedJob?.cancel()
        _state.value = _state.value.copy(pickerOpen = false, copied = false, toast = null, saved = null)
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val day = today()
            val loaded = getProfilePage(day)
            openedToday = day
            view = loaded
            form = loaded.form
            render(_state.value.copy(loaded = true, isLight = loaded.isLight))
        }
    }

    /** آواتار یا نشان مداد: باز/بستن انتخابگر (`p(!m)`). */
    fun togglePicker() = render(_state.value.copy(pickerOpen = !_state.value.pickerOpen))

    fun selectEmoji(emoji: String) = edit { ProfilePageRules.withEmoji(it, emoji) }

    fun selectColor(colorId: String) = edit { ProfilePageRules.withColor(it, colorId) }

    fun setFirstName(value: String) = edit { ProfilePageRules.withFirstName(it, value) }

    fun setLastName(value: String) = edit { ProfilePageRules.withLastName(it, value) }

    fun setMobile(value: String) = edit { ProfilePageRules.withMobile(it, value) }

    fun setEmail(value: String) = edit { ProfilePageRules.withEmail(it, value) }

    /**
     * «ذخیره و تأیید». true یعنی فرم معتبر است (با [edit] ذخیره و سپس [ProfileUiState.saved]؛ بی آن وصل نیست)؛ false یعنی خطا
     * نشان داده شد.
     */
    fun save(): Boolean {
        val current = form ?: return false
        val errors = ProfileSaveRules.validate(current)
        if (errors.isEmpty()) {
            val e = edit ?: return true
            val initial = view?.form ?: return true
            if (saving) return true
            saving = true
            viewModelScope.launch {
                try {
                    if (e.save(initial, current, openedToday) is ProfileSavePlan.Valid) {
                        toastJob?.cancel()
                        render(_state.value.copy(toast = null, pickerOpen = false, saved = ProfileSavedUi(++savedSeq, ProfileSaveRules.SAVED_TOAST)))
                    }
                } finally {
                    saving = false
                }
            }
            return true
        }
        form = ProfileSaveRules.withErrors(current, errors)
        render(_state.value)
        showToast(errors.first().message)
        return false
    }

    /** دکمهٔ «کد کاربر» (`T` در `Gq`). */
    fun copyCode() {
        val code = view?.userCode ?: return
        if (copyToClipboard(code)) {
            copiedJob?.cancel()
            render(_state.value.copy(copied = true))
            showToast(COPIED_TOAST)
            copiedJob = viewModelScope.launch {
                delay(COPIED_MS)
                render(_state.value.copy(copied = false))
            }
        } else {
            showToast("کد: $code")
        }
    }

    /** میزبان پیام ذخیره را نشان داد و صفحه را بست. */
    fun consumeSaved() {
        render(_state.value.copy(saved = null))
    }

    /** پایان زمان پیام (۳ ثانیه، مثل 078) یا کشیدن آن. */
    fun dismissToast() {
        toastJob?.cancel()
        render(_state.value.copy(toast = null))
    }

    private fun showToast(text: String) {
        toastJob?.cancel()
        val toast = ProfileToastUi(++toastSeq, text)
        render(_state.value.copy(toast = toast))
        toastJob = viewModelScope.launch {
            delay(TOAST_MS)
            if (_state.value.toast?.id == toast.id) render(_state.value.copy(toast = null))
        }
    }

    private fun edit(change: (ProfileForm) -> ProfileForm) {
        val current = form ?: return
        form = change(current)
        render(_state.value)
    }

    private fun render(base: ProfileUiState) {
        val v = view
        val f = form
        if (v == null || f == null) {
            _state.value = base
            return
        }
        _state.value = base.copy(
            title = ProfilePageRules.title(f),
            userCodeText = v.userCodeText,
            membershipDate = v.membershipDate,
            avatarEmoji = f.avatarEmoji,
            avatarColorId = ProfilePageRules.color(f).id,
            firstName = f.firstName,
            lastName = f.lastName,
            mobile = f.mobile,
            email = f.email,
            errors = f.errors,
            colors = ProfileAvatarColors.COLORS,
            emojiGroups = ProfileAvatarColors.EMOJI_GROUPS,
        )
    }

    companion object {
        /** «کد کاربری در کلیپ‌بورد کپی شد ✓» بی «✓» پایانی (`__hesabnoToast` در 078). */
        const val COPIED_TOAST = "کد کاربری در کلیپ‌بورد کپی شد"
        const val TOAST_MS = 3000L

        /**
         * رفتار WebView (B9، فقط مستندسازی): `navigator.clipboard.writeText` یک promise است و شکست آن گرفته نمی‌شود؛ پس `Gq` در هر
         * حال ✓ و «کد کاربری در کلیپ‌بورد کپی شد ✓» را نشان می‌دهد و «کد: …» فقط وقتی `writeText` همان لحظه خطا پرتاب کند.
         */
        fun webViewCopyToast(code: String, writeTextThrowsSynchronously: Boolean): String =
            if (writeTextThrowsSynchronously) "کد: $code" else "کد کاربری در کلیپ‌بورد کپی شد ✓"
        const val COPIED_MS = 2000L
    }
}
