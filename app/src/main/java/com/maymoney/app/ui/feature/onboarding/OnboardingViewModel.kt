package com.maymoney.app.ui.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.OnboardingLaunch
import com.maymoney.app.domain.model.OnboardingPreferences
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.onboarding.EditOnboardingUseCase
import com.maymoney.app.domain.usecase.onboarding.OnboardingRules
import com.maymoney.app.domain.usecase.settings.EditPermissionsUseCase
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.state.DeviceRequestUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * اجرای اول نسخهٔ نصبی (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸؛ برگردان `src/scripts/217-hesabno-first-run-profile.js`): تور معرفی
 * چهار اسلایدی و فرم شروع کار «بازیابی ← مشخصات شما ← دسترسی‌ها ← یادآورها». هر نوشتن با [edit] همان لحظهٔ WebView است، فقط در
 * `stored_values`/`user_profile` پایگاه Native (هرگز `kv_store`، هرگز `hesabno:currency` — B146).
 *
 * - [launch]: نسخهٔ نصبی، یک بار پس از دادهٔ اجرای اول؛ فقط اگر `first_run_profile_done` نباشد (همان کلید WebView) دیده می‌شود.
 * - [previewStart]: پیش‌نمایش debug (مثل `?firstRun=1`): همیشه باز می‌شود.
 * - گام دسترسی‌ها همان قاعده و همان مسیر درخواست «مدیریت دسترسی‌ها» را دارد ([permissions]، C-8c): کلید روشن ⇒ خاموش در
 *   `hesabno:permissions`، خاموش ⇒ پنجرهٔ مجوز اندروید با [OnboardingUiState.deviceRequest] در میزبان و پاسخ با [deviceRequestDone].
 * - بازیابی (برش پشتیبان‌گیری؛ **B147 جایگزین شد**): «بازیابی از گوگل درایو» / «انتخاب فایل پشتیبان» مثل 217 فایل را با انتخابگر
 *   اندروید می‌گیرند ([OnboardingUiState.restoreRequest] در میزبان) و [restoreText] همان `applyBackupJsonString` را با [restoreBackup]
 *   (`BackupWriteRepository.onboardingRestore`، همه‌چیز یا هیچ، بی `hesabno:currency`) اجرا می‌کند؛ موفقیت ⇒ نام/موبایل از پروفایل
 *   بازیابی‌شده ([restoredProfile]) و برچسب «بعدی» بی پیکان.
 *
 * کنش‌ها زیر یک قفل به ترتیب اجرا می‌شوند (مثل قفل ۲۱۰ms جابه‌جایی گام‌های 217 که دو لمس پیاپی را یکی نمی‌کند).
 */
class OnboardingViewModel(
    private val edit: EditOnboardingUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> String,
    private val permissions: EditPermissionsUseCase? = null,
    /** بازیابی JSON اجرای اول (`applyBackupJsonString`)؛ null = بی نوشتن (آزمون‌ها). */
    private val restoreBackup: (suspend (String) -> com.maymoney.app.domain.model.BackupWriteResult)? = null,
    /** پروفایل پس از بازیابی: نام، نام خانوادگی، موبایل (`firstName || fullName` …). */
    private val restoredProfile: suspend () -> Triple<String, String, String>? = { null },
    /** گام ۷ (پیامک گوشی): «پیامک بانکی» در گام دسترسی‌ها تازه مجاز شد ⇒ میزبان صندوق پیامک گوشی را بی‌صدا می‌افزاید. */
    private val onSmsGranted: (() -> Unit)? = null,
    /** N20: «ورود با گوگل» و پشتیبان ابری (null یا ناموجود = همان دکمهٔ درایو پیشین). */
    private val cloud: com.maymoney.app.domain.usecase.cloud.CloudSyncUseCase? = null,
    /** N20: «ادغام» پشتیبان ابری با دادهٔ فعلی (همان بازیابی ادغام صفحهٔ پشتیبان‌گیری)؛ null = فقط جایگزینی. */
    private val mergeBackup: (suspend (String) -> com.maymoney.app.domain.model.BackupWriteResult)? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    private val lock = Mutex()
    private var requestSeq = 0L

    /** ساعت آغازین گام یادآورها (`dailyReminderTime`) برای `clean(timeInput.value) || dailyReminderTime || "21:00"`. */
    private var initialTime = OnboardingRules.DEFAULT_TIME

    /** نسخهٔ نصبی: باز شدن برنامه (`startFirstRun`). */
    fun launch() = act { open(edit.start()) }

    /** پیش‌نمایش debug: منوی آزمایشی «اجرای اول». */
    fun previewStart() = act { open(edit.forceStart()) }

    private suspend fun open(launch: OnboardingLaunch) {
        if (launch == OnboardingLaunch.NONE) {
            _state.value = _state.value.copy(visible = false, startResolved = true)
            return
        }
        val prefs = edit.preferences()
        initialTime = prefs.time
        _state.value = OnboardingUiState(
            visible = true,
            step = if (launch == OnboardingLaunch.INTRO) OnboardingStep.INTRO else OnboardingStep.RESTORE,
            isLight = storedValues.get(HomeSettings.KEY_THEME)?.rawValue == "light",
            permissions = readPermissions(),
            dailyReminder = prefs.dailyReminder,
            time = prefs.time,
            timeLabel = OnboardingRules.timeLabel(prefs.time),
            checkAlertDays = prefs.checkAlertDays,
            cloudSignIn = cloud?.available == true,
            finishedSeq = _state.value.finishedSeq,
            startResolved = true,
        )
    }

    /** «بعدی ←» تور: اسلاید بعد، یا در اسلاید آخر پایان تور (`finish()` ⇒ `first_run_intro_done = "1"`) و فرم. */
    fun nextSlide() = act {
        val s = _state.value
        if (s.step != OnboardingStep.INTRO) return@act
        if (s.slide < OnboardingRules.SLIDES.size - 1) {
            _state.value = s.copy(slide = s.slide + 1)
        } else {
            finishIntro()
        }
    }

    /** «رد کردن». */
    fun skipIntro() = act { if (_state.value.step == OnboardingStep.INTRO) finishIntro() }

    private suspend fun finishIntro() {
        edit.finishIntro()
        _state.value = _state.value.copy(step = OnboardingStep.RESTORE)
    }

    /** «بازیابی از گوگل درایو»: متن وضعیت پاک و انتخابگر درایو در میزبان (`readFromCloudDrive` ⇒ `pickCloudBackupToRestore`). */
    fun restore() {
        if (cloud?.available == true) { signInWithGoogle(); return }
        _state.value = _state.value.copy(restoreStatus = "", restoreRequest = OnboardingRestoreRequest.DRIVE)
    }

    /** «انتخاب فایل پشتیبان»: متن وضعیت پاک و انتخابگر فایل اندروید (`fileInput.click()`). */
    fun restoreFile() {
        _state.value = _state.value.copy(restoreStatus = "", restoreRequest = OnboardingRestoreRequest.FILE)
    }

    fun consumeRestoreRequest() { _state.value = _state.value.copy(restoreRequest = null) }

    /** متن فایل انتخاب‌شده (null = لغو؛ [message] متن وضعیت بی بازیابی، مثل درایو ناموجود). */
    fun restoreText(text: String?, message: String? = null) = act {
        if (text == null) {
            if (message != null) _state.value = _state.value.copy(restoreStatus = message)
            return@act
        }
        val run = restoreBackup ?: return@act
        val result = runCatching { run(text) }.getOrElse { com.maymoney.app.domain.model.BackupWriteResult(false, OnboardingRules.RESTORE_ERROR) }
        if (!result.ok) {
            _state.value = _state.value.copy(restoreStatus = result.message ?: OnboardingRules.RESTORE_ERROR)
            return@act
        }
        val profile = restoredProfile()
        _state.value = _state.value.copy(
            restoreStatus = result.message.orEmpty(),
            restored = true,
            first = profile?.first ?: _state.value.first,
            last = profile?.second ?: _state.value.last,
            mobile = profile?.third ?: _state.value.mobile,
        )
    }

    // ———————————————— N20: ورود با گوگل و بازیابی پشتیبان ابری ————————————————

    private var cloudMode: com.maymoney.app.domain.model.BackupRestoreMode? = null

    /**
     * «ورود با گوگل»: پیوند حساب؛ بی پشتیبان ابری = فقط پیوند («ثبت‌نام»)؛ با پشتیبان = پیشنهاد بازیابی آخرین نسخه با «جایگزینی کامل»/«ادغام».
     * هر خطا نرم و در متن وضعیت (اینترنت/VPN)؛ «بعدی» همیشه بی ورود ادامه می‌دهد.
     */
    fun signInWithGoogle() {
        val c = cloud ?: return
        if (_state.value.cloudBusy) return
        _state.value = _state.value.copy(cloudBusy = true, restoreStatus = "", cloudOffer = null)
        viewModelScope.launch {
            val status = when (val r = c.signIn()) {
                is com.maymoney.app.domain.model.CloudAuthResult.Linked -> {
                    val (files, failure) = c.listBackups()
                    when {
                        failure != null -> "حساب ${r.email} متصل شد. " + failure.message
                        files.isEmpty() -> "حساب ${r.email} متصل شد ✓ پشتیبان ابری‌ای نبود؛ از این پس پشتیبان‌ها خودکار در گوگل ذخیره می‌شوند."
                        else -> {
                            _state.value = _state.value.copy(cloudOffer = OnboardingRules.cloudOffer(r.email, files.size, files.first().name))
                            ""
                        }
                    }
                }
                com.maymoney.app.domain.model.CloudAuthResult.Cancelled -> ""
                is com.maymoney.app.domain.model.CloudAuthResult.Unavailable -> r.message
                is com.maymoney.app.domain.model.CloudAuthResult.Failed -> r.message
            }
            _state.value = _state.value.copy(cloudBusy = false, restoreStatus = status)
        }
    }

    /** «جایگزینی کامل» یا «ادغام» پیشنهاد بازیابی (پاسخ گذرواژه با [cloudPassphraseEntered]). */
    fun cloudRestore(mode: com.maymoney.app.domain.model.BackupRestoreMode, passphrase: String? = null) {
        val c = cloud ?: return
        if (_state.value.cloudBusy) return
        cloudMode = mode
        _state.value = _state.value.copy(cloudBusy = true, cloudPassphrase = null, restoreStatus = OnboardingRules.CLOUD_DOWNLOADING)
        viewModelScope.launch {
            when (val r = c.latestText(passphrase, interactive = true)) {
                is com.maymoney.app.domain.model.CloudRestoreText.Ready -> {
                    _state.value = _state.value.copy(cloudBusy = false, cloudOffer = null, restoreStatus = "")
                    if (mode == com.maymoney.app.domain.model.BackupRestoreMode.MERGE && mergeBackup != null) {
                        applyRestore(r.text, mergeBackup)
                    } else {
                        restoreText(r.text)
                    }
                }
                com.maymoney.app.domain.model.CloudRestoreText.NoBackups ->
                    _state.value = _state.value.copy(cloudBusy = false, cloudOffer = null, restoreStatus = OnboardingRules.CLOUD_NONE)
                is com.maymoney.app.domain.model.CloudRestoreText.NeedsPassword ->
                    _state.value = _state.value.copy(cloudBusy = false, cloudPassphrase = r.wrong, restoreStatus = "")
                is com.maymoney.app.domain.model.CloudRestoreText.Failed ->
                    _state.value = _state.value.copy(cloudBusy = false, restoreStatus = r.message)
            }
        }
    }

    /** گذرواژهٔ پنجرهٔ میزبان (null = انصراف). */
    fun cloudPassphraseEntered(passphrase: String?) {
        val mode = cloudMode
        _state.value = _state.value.copy(cloudPassphrase = null)
        if (passphrase == null || mode == null) return
        cloudRestore(mode, passphrase)
    }

    /** «فعلاً نه»: پیشنهاد بسته؛ حساب متصل می‌ماند (پشتیبان‌های بعدی خودکار). */
    fun cloudDecline() {
        _state.value = _state.value.copy(cloudOffer = null, restoreStatus = OnboardingRules.CLOUD_DECLINED)
    }

    private fun applyRestore(text: String, run: suspend (String) -> com.maymoney.app.domain.model.BackupWriteResult) = act {
        val result = runCatching { run(text) }.getOrElse { com.maymoney.app.domain.model.BackupWriteResult(false, OnboardingRules.RESTORE_ERROR) }
        if (!result.ok) {
            _state.value = _state.value.copy(restoreStatus = result.message ?: OnboardingRules.RESTORE_ERROR)
            return@act
        }
        val profile = restoredProfile()
        _state.value = _state.value.copy(
            restoreStatus = result.message ?: OnboardingRules.CLOUD_MERGED,
            restored = true,
            first = profile?.first ?: _state.value.first,
            last = profile?.second ?: _state.value.last,
            mobile = profile?.third ?: _state.value.mobile,
        )
    }

    fun goProfile() = show(OnboardingStep.PROFILE)

    fun backToRestore() = show(OnboardingStep.RESTORE)

    fun backToProfile() = show(OnboardingStep.PROFILE)

    fun nextFromPermissions() = show(OnboardingStep.PREFERENCES)

    fun backToPermissions() = show(OnboardingStep.PERMISSIONS)

    private fun show(step: OnboardingStep) = act {
        val permissions = if (step == OnboardingStep.PERMISSIONS) readPermissions() else _state.value.permissions
        _state.value = _state.value.copy(step = step, permissions = permissions)
    }

    /** ورودی‌ها: مثل رویداد `input` در 217 فقط حلقهٔ نامعتبر با مقدار غیرخالی برداشته می‌شود؛ متن خطا تا «بعدی» بعدی می‌ماند. */
    fun setFirst(value: String) {
        val s = _state.value
        _state.value = s.copy(first = value, firstInvalid = s.firstInvalid && OnboardingRules.clean(value).isEmpty())
    }

    fun setLast(value: String) {
        val s = _state.value
        _state.value = s.copy(last = value, lastInvalid = s.lastInvalid && OnboardingRules.clean(value).isEmpty())
    }

    fun setMobile(value: String) {
        val s = _state.value
        _state.value = s.copy(mobile = value, mobileInvalid = s.mobileInvalid && OnboardingRules.clean(value).isEmpty())
    }

    /** «بعدی» گام مشخصات (`validate()` + ذخیرهٔ پروفایل با تاریخ عضویت امروز اگر نیست) و رفتن به دسترسی‌ها. */
    fun submitProfile() = act {
        val s = _state.value
        if (s.step != OnboardingStep.PROFILE) return@act
        val check = edit.saveProfile(s.first, s.last, s.mobile, today())
        var next = s.copy(
            firstError = check.firstError,
            lastError = check.lastError,
            mobileError = check.mobileError,
            firstInvalid = check.firstError.isNotEmpty(),
            lastInvalid = check.lastError.isNotEmpty(),
            mobileInvalid = check.mobileError.isNotEmpty(),
        )
        if (check.valid) next = next.copy(step = OnboardingStep.PERMISSIONS, permissions = readPermissions())
        _state.value = next
    }

    /** کلید یک دسترسی (`toggleOrRequestPerm`). */
    fun togglePermission(key: PermissionKey) = act {
        val p = permissions ?: return@act
        val before = smsGranted(_state.value.permissions)
        val outcome = p.toggle(key)
        var next = _state.value.copy(permissions = readPermissions())
        if (!before && smsGranted(next.permissions)) onSmsGranted?.invoke()
        outcome.request?.let { next = next.copy(deviceRequest = DeviceRequestUi(++requestSeq, it)) }
        _state.value = next
    }

    /** میزبان پنجرهٔ مجوز را بست: نتیجه از وضعیت واقعی گوشی نوشته و کلیدها دوباره خوانده می‌شوند (`syncPermsUi`). */
    fun deviceRequestDone() {
        val pending = _state.value.deviceRequest ?: return
        _state.value = _state.value.copy(deviceRequest = null)
        act {
            val before = smsGranted(_state.value.permissions)
            permissions?.deviceResult(pending.request.keys)
            _state.value = _state.value.copy(permissions = readPermissions())
            if (!before && smsGranted(_state.value.permissions)) onSmsGranted?.invoke()
        }
    }

    /** بازگشت به برنامه (`hn-permissions-updated` / `onResume`): فقط خواندن. */
    fun refreshPermissions() = act {
        if (_state.value.visible) _state.value = _state.value.copy(permissions = readPermissions())
    }

    fun toggleDaily() {
        _state.value = _state.value.copy(dailyReminder = !_state.value.dailyReminder)
    }

    /** `change` ورودی ساعت: فقط مقدار غیرخالی نگه داشته می‌شود. */
    fun setTime(value: String) {
        val v = OnboardingRules.clean(value)
        if (v.isNotEmpty()) _state.value = _state.value.copy(time = v, timeLabel = OnboardingRules.timeLabel(v))
    }

    fun selectDays(id: String) {
        _state.value = _state.value.copy(checkAlertDays = id)
    }

    /** «ورود به برنامه»: یادآوری، ساعت، روزها و `first_run_profile_done = "1"`؛ `in_progress` حذف و صفحه‌ها تازه می‌شوند. */
    fun finish() = act {
        val s = _state.value
        if (s.step != OnboardingStep.PREFERENCES) return@act
        edit.finish(OnboardingPreferences(s.dailyReminder, s.time, s.checkAlertDays), initialTime)
        _state.value = s.copy(visible = false, finishedSeq = s.finishedSeq + 1)
    }

    /**
     * Back سیستم (فقط Native؛ WebView هیچ Back جدایی برای فرم ندارد): گام قبلی مثل دکمه‌های «قبلی»/«بازگشت…». در تور و گام
     * بازیابی false (میزبان نسخهٔ نصبی برنامه را می‌بندد؛ پیش‌نمایش debug فقط پنجره را می‌بندد با [closePreview]).
     */
    fun back(): Boolean {
        val target = when (_state.value.step) {
            OnboardingStep.PROFILE -> OnboardingStep.RESTORE
            OnboardingStep.PERMISSIONS -> OnboardingStep.PROFILE
            OnboardingStep.PREFERENCES -> OnboardingStep.PERMISSIONS
            OnboardingStep.INTRO, OnboardingStep.RESTORE -> return false
        }
        show(target)
        return true
    }

    /** پیش‌نمایش debug: بستن بی نوشتن (اجرای بعد از همان پرچم‌ها ادامه می‌دهد). */
    fun closePreview() {
        _state.value = _state.value.copy(visible = false)
    }

    private fun smsGranted(list: List<OnboardingPermissionUi>): Boolean = list.any { it.key == PermissionKey.SMS && it.granted }

    private suspend fun readPermissions(): List<OnboardingPermissionUi> {
        val granted = permissions?.granted().orEmpty()
        return OnboardingRules.PERMISSIONS.map { (key, title, reason) ->
            val k = PermissionKey.entries.first { it.key == key }
            OnboardingPermissionUi(k, title, reason, granted[k] == true)
        }
    }

    private fun act(block: suspend () -> Unit) {
        viewModelScope.launch { lock.withLock { block() } }
    }

    companion object {
        /** متن‌های ثابت 217 برای Composableها (بی وابستگی رابط به use case). */
        val TEXTS: OnboardingTexts = OnboardingTexts(
            brand = OnboardingRules.BRAND,
            next = OnboardingRules.NEXT,
            skip = OnboardingRules.SKIP,
            slides = OnboardingRules.SLIDES,
            kickers = OnboardingRules.SLIDES.indices.map { OnboardingRules.kicker(it) },
            restoreTitle = OnboardingRules.RESTORE_TITLE,
            restoreDrive = OnboardingRules.RESTORE_DRIVE,
            restoreFile = OnboardingRules.RESTORE_FILE,
            nextPlain = OnboardingRules.NEXT_PLAIN,
            previous = OnboardingRules.PREVIOUS,
            profileTitle = OnboardingRules.PROFILE_TITLE,
            firstLabel = OnboardingRules.FIRST_LABEL,
            lastLabel = OnboardingRules.LAST_LABEL,
            mobileLabel = OnboardingRules.MOBILE_LABEL,
            firstPlaceholder = OnboardingRules.FIRST_PLACEHOLDER,
            lastPlaceholder = OnboardingRules.LAST_PLACEHOLDER,
            mobilePlaceholder = OnboardingRules.MOBILE_PLACEHOLDER,
            permissionsTitle = OnboardingRules.PERMISSIONS_TITLE,
            permissionsSub = OnboardingRules.PERMISSIONS_SUB,
            preferencesTitle = OnboardingRules.PREFERENCES_TITLE,
            dailyLabel = OnboardingRules.DAILY_LABEL,
            daysLabel = OnboardingRules.DAYS_LABEL,
            dayOptions = OnboardingRules.DAY_OPTIONS.map { (id, label) -> id to label.substringBefore(' ') },
            dayWord = OnboardingRules.DAY_OPTIONS.first().second.substringAfter(' '),
            finish = OnboardingRules.FINISH,
            backToPermissions = OnboardingRules.BACK_TO_PERMISSIONS,
            cloudSignIn = OnboardingRules.CLOUD_SIGN_IN,
            cloudSkip = OnboardingRules.CLOUD_SKIP,
            cloudReplace = OnboardingRules.CLOUD_REPLACE,
            cloudMerge = OnboardingRules.CLOUD_MERGE,
            cloudLater = OnboardingRules.CLOUD_LATER,
            cloudBusy = OnboardingRules.CLOUD_BUSY,
        )
    }
}
