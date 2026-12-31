package com.maymoney.app.ui.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.BackupPageSource
import com.maymoney.app.domain.model.DataHealthReport
import com.maymoney.app.domain.model.BackupRestoreChoice
import com.maymoney.app.domain.model.BackupRestoreMode
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.repository.BackupWriteRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.backup.BackupWriteRules
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import com.maymoney.app.domain.usecase.backup.BackupPageRules
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.maymoney.app.domain.model.CloudAuthResult
import com.maymoney.app.domain.model.CloudRestoreText
import com.maymoney.app.domain.model.CloudSyncOutcome
import com.maymoney.app.domain.model.CloudSyncStatus
import com.maymoney.app.domain.usecase.cloud.CloudSyncUseCase

/**
 * پنجرهٔ فقط-خواندنی «پشتیبان‌گیری و بازیابی داده‌ها» (بند ۷-۲، `vq`). داده را با [getPage] (همان `GetBackupPageUseCase.invoke`)
 * می‌خواند و «بررسی سلامت داده‌ها» را با [checkHealth] فقط روی لمس اجرا می‌کند. برخلاف WebView با باز شدن پنجره
 * `hesabno:local_snapshots` بازنویسی نمی‌شود و `hesabno:currency` خوانده نمی‌شود؛ هیچ چیز نوشته نمی‌شود. [today] امروز تهران
 * برای برچسب «امروز/دیروز» تاریخ همگام‌سازی درایو.
 */
class BackupViewModel(
    private val getPage: suspend () -> BackupPageSource,
    private val checkHealth: suspend () -> DataHealthReport,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
    /** برش پشتیبان‌گیری (نسخهٔ نصبی): نوشتن‌ها؛ null = پنجرهٔ فقط‌خواندنی بند ۷ (آزمون‌های قدیمی). */
    private val writes: BackupWriteRepository? = null,
    private val clock: () -> BackupStamp = { stampAt(System.currentTimeMillis()) },
    /** B199: پشتیبان خودکار روزانه (null = بخش دیده نمی‌شود؛ آزمون‌های قدیمی). */
    private val autoBackup: com.maymoney.app.domain.usecase.backup.AutoBackupUseCase? = null,
    /** N20: همگام‌سازی گوگل (null = آزمون‌های قدیمی؛ بخش همان «ورود با گوگل» غیرفعال را نشان می‌دهد). */
    private val cloud: CloudSyncUseCase? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    /** باز شدن پنجره (از «بیشتر» یا «فایل‌های خروجی»): زبانهٔ پشتیبان‌گیری، بی‌نتیجهٔ سلامت و بی‌لایهٔ ریست. */
    fun open() {
        _state.value = _state.value.copy(
            tab = BackupTab.BACKUP, health = null, resetOpen = false, preview = null, rejected = null, pin = null, repairMessages = emptyMap(),
        )
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            val view = BackupPageRules.view(getPage())
            val sync = view.driveLastSync.trim()
            val datePart = sync.substringBefore(' ')
            val timePart = if (' ' in sync) sync.substringAfter(' ').trim() else ""
            _state.value = _state.value.copy(
                loaded = true,
                themeRaw = theme,
                lastBackupText = Numbers.toPersianDigits(view.lastBackupText),
                documentBadge = Numbers.toPersianDigits(view.documentCount.toString()) + " سند فعال",
                driveConnected = view.driveConnected,
                driveFileText = if (view.driveConnected) {
                    "فایل متصل: ${view.driveFileName}" + if (sync.isNotEmpty()) " • آخرین همگام‌سازی:" else ""
                } else {
                    DRIVE_DESCRIPTION
                },
                driveSyncDate = if (view.driveConnected && sync.isNotEmpty()) RelativeDateLabel.label(datePart, today()) else "",
                driveSyncTime = if (view.driveConnected && sync.isNotEmpty()) Numbers.toPersianDigits(timePart) else "",
                safetyAvailable = writes?.hasResetSafety() == true,
            )
            refreshAuto()
            refreshCloud()
        }
    }

    // ———————————————— N20: همگام‌سازی گوگل ————————————————

    private fun refreshCloud() {
        val c = cloud
        if (c == null) {
            _state.value = _state.value.copy(cloudAvailable = false, cloudEmail = null)
            return
        }
        val st = c.status()
        _state.value = _state.value.copy(
            cloudAvailable = c.available,
            cloudEmail = st.email,
            cloudEncrypted = st.encrypted,
            cloudLastSyncText = st.lastSyncMillis?.let { CLOUD_LAST_PREFIX + jalaliLabel(it) } ?: CLOUD_NEVER,
            cloudNote = cloudNote(st),
        )
    }

    /** «امروز، ۱۷:۵۳» / «دیروز، …» / «۸ دی ۱۴۰۵، ۱۷:۵۳» (تقویم شمسی تهران). */
    private fun jalaliLabel(millis: Long): String {
        val s = stampAt(millis)
        val time = s.fileStamp.substringAfter('_').split('-').take(2).joinToString(":")
        return RelativeDateLabel.label(s.shamsiDate, today()) + "، " + Numbers.toPersianDigits(time)
    }

    private fun cloudNote(st: CloudSyncStatus): String = when (st.lastOutcome) {
        CloudSyncOutcome.NEEDS_SIGN_IN -> CloudSyncUseCase.NEEDS_SIGN_IN_TEXT
        CloudSyncOutcome.NETWORK_ERROR -> CLOUD_QUEUED_OFFLINE
        CloudSyncOutcome.UNAVAILABLE -> CloudSyncUseCase.UNAVAILABLE_TEXT
        CloudSyncOutcome.FAILED -> CloudSyncUseCase.FAILED_TEXT
        else -> if (st.pending) CLOUD_PENDING else ""
    }

    private fun launchCloud(block: suspend (CloudSyncUseCase) -> Unit) {
        val c = cloud ?: return
        if (_state.value.cloudBusy) return
        if (!c.available) { post(toastText = CLOUD_ONLY_INSTALLED); return }
        _state.value = _state.value.copy(cloudBusy = true)
        viewModelScope.launch {
            try {
                block(c)
            } finally {
                _state.value = _state.value.copy(cloudBusy = false)
                refreshCloud()
            }
        }
    }

    /** «ورود با گوگل»: پیوند؛ اگر ابر پشتیبان دارد پرسش بازیابی، وگرنه نخستین نسخه همین حالا بالا می‌رود. */
    fun cloudSignIn() = launchCloud { c ->
        when (val r = c.signIn()) {
            is CloudAuthResult.Linked -> {
                post(toastText = "حساب ${r.email} متصل شد ✓")
                val (files, failure) = c.listBackups()
                when {
                    failure != null -> post(toastText = failure.message)
                    files.isNotEmpty() -> post(
                        BackupRequest.Confirm(cloudRestorePrompt(files.size, files.first().name), BackupConfirmAction.CLOUD_RESTORE),
                    )
                    else -> toastOutcome(c.sync(clock(), force = true, interactive = true))
                }
            }
            CloudAuthResult.Cancelled -> Unit
            is CloudAuthResult.Unavailable -> post(BackupRequest.Alert(r.message))
            is CloudAuthResult.Failed -> post(toastText = r.message)
        }
    }

    /** «همگام‌سازی الان»: همیشه یک نسخهٔ تازه (حتی بی تغییر). */
    fun cloudSyncNow() = launchCloud { c -> toastOutcome(c.sync(clock(), force = true, interactive = true)) }

    fun cloudSignOut() {
        if (cloud?.status()?.linked != true) return
        post(BackupRequest.Confirm(CLOUD_SIGN_OUT_PROMPT, BackupConfirmAction.CLOUD_SIGN_OUT))
    }

    /** کلید رمزگذاری: خاموش ⇒ بی پرسش؛ روشن ⇒ پنجرهٔ گذرواژه در میزبان. */
    fun cloudToggleEncryption() {
        val c = cloud ?: return
        if (c.status().encrypted) {
            c.setPassphrase(null)
            post(toastText = CLOUD_ENCRYPT_OFF)
            refreshCloud()
        } else {
            post(BackupRequest.CloudPassphrase(forRestore = false))
        }
    }

    /** گذرواژهٔ واردشده در پنجرهٔ میزبان (null = انصراف). */
    fun cloudPassphraseEntered(forRestore: Boolean, passphrase: String?) {
        val c = cloud ?: return
        if (passphrase == null) return
        if (forRestore) {
            restoreFromCloud(passphrase)
            return
        }
        val error = c.setPassphrase(passphrase)
        if (error != null) {
            post(toastText = error)
        } else {
            post(toastText = CLOUD_ENCRYPT_ON)
        }
        refreshCloud()
    }

    /** «بازیابی آخرین پشتیبان ابری»: همان مسیر «انتخاب فایل پشتیبان» (آنالیز ⇒ جایگزینی کامل/ادغام ⇒ پرسش تأیید). */
    fun restoreFromCloud(passphrase: String? = null) {
        if (writes == null) return
        if (cloud?.status()?.linked != true) { cloudSignIn(); return }
        launchCloud { c ->
            when (val r = c.latestText(passphrase, interactive = true)) {
                is CloudRestoreText.Ready -> analyze(r.text, fromDrive = true)
                CloudRestoreText.NoBackups -> post(toastText = CLOUD_NO_BACKUPS)
                is CloudRestoreText.NeedsPassword -> post(BackupRequest.CloudPassphrase(forRestore = true, wrong = r.wrong))
                is CloudRestoreText.Failed -> post(toastText = r.message)
            }
        }
    }

    private fun toastOutcome(outcome: CloudSyncOutcome) {
        val text = when (outcome) {
            CloudSyncOutcome.UPLOADED -> CLOUD_UPLOADED
            CloudSyncOutcome.UNCHANGED -> CLOUD_UPLOADED
            CloudSyncOutcome.EMPTY_DATABASE -> CLOUD_EMPTY
            CloudSyncOutcome.FIRST_RUN_PENDING -> CLOUD_EMPTY
            CloudSyncOutcome.NOT_LINKED -> CloudSyncUseCase.NOT_LINKED_TEXT
            CloudSyncOutcome.NEEDS_SIGN_IN -> CloudSyncUseCase.NEEDS_SIGN_IN_TEXT
            CloudSyncOutcome.NETWORK_ERROR -> CloudSyncUseCase.NETWORK_TEXT
            CloudSyncOutcome.UNAVAILABLE -> CloudSyncUseCase.UNAVAILABLE_TEXT
            CloudSyncOutcome.FAILED -> CloudSyncUseCase.FAILED_TEXT
        }
        post(toastText = text)
    }

    // ———————————————— B199: پشتیبان خودکار روزانه ————————————————

    private suspend fun refreshAuto() {
        val auto = autoBackup ?: return
        val status = auto.status()
        val today = today().toStorageString()
        _state.value = _state.value.copy(
            autoAvailable = writes != null,
            autoEnabled = status.enabled,
            autoLastText = status.lastCreatedAt?.let { AUTO_LAST_PREFIX + Numbers.toPersianDigits(it) } ?: AUTO_NONE,
            autoFiles = status.files.map { f ->
                val date = com.maymoney.app.domain.usecase.backup.AutoBackupRules.dateOf(f.name).orEmpty()
                AutoBackupFileUi(
                    f.name,
                    if (date.isEmpty()) {
                        f.name
                    } else {
                        // N20: نام تازه ساعت هم دارد («امروز • ۱۷:۵۳»).
                        com.maymoney.app.domain.usecase.loans.LoanPageRules.dateLabel(date, today) +
                            (com.maymoney.app.domain.usecase.backup.AutoBackupRules.timeOf(f.name)?.let { " • " + Numbers.toPersianDigits(it) } ?: "")
                    },
                    sizeText(f.sizeBytes),
                )
            },
        )
    }

    /** کلید «پشتیبان خودکار»: روشن کردن، اگر موعد است، همان لحظه پشتیبان امروز را می‌نویسد. */
    fun toggleAuto() {
        val auto = autoBackup ?: return
        if (writes == null) return
        viewModelScope.launch {
            val on = !auto.enabled()
            auto.setEnabled(on)
            if (on) runCatching { auto.runIfDue(com.maymoney.app.domain.model.AutoBackupTrigger.APP_OPEN, clock()) }
            refreshAuto()
        }
    }

    /** «بازگردانی» یک فایل پشتیبان خودکار: همان مسیر «انتخاب فایل پشتیبان از دستگاه» (آنالیز ⇒ انتخاب حالت ⇒ پرسش تأیید ⇒ بازیابی). */
    fun restoreAuto(name: String) {
        val auto = autoBackup ?: return
        if (writes == null) return
        viewModelScope.launch { analyze(auto.read(name)) }
    }

    private var pendingAutoSave: String? = null

    /** «ذخیره / اشتراک» یک فایل پشتیبان خودکار: همان پنجرهٔ ذخیرهٔ سیستم دکمهٔ JSON (درایو، Downloads، …)، بی ثبت «آخرین پشتیبان‌گیری». */
    fun saveAuto(name: String) {
        val auto = autoBackup ?: return
        if (writes == null) return
        viewModelScope.launch {
            val text = auto.read(name)
            if (text == null) { post(toastText = AUTO_READ_FAILED); refreshAuto(); return@launch }
            pendingJson = null
            pendingAutoSave = name
            post(BackupRequest.SaveJson(name, text))
        }
    }

    fun selectTab(tab: BackupTab) {
        // `j("backup"), V(null), C(null)` / `j("restore"), C(null)`.
        _state.value = if (tab == BackupTab.BACKUP) _state.value.copy(tab = tab, preview = null, rejected = null) else _state.value.copy(tab = tab, rejected = null)
    }

    /** «بررسی سلامت داده‌ها» (078): فقط خواندن و شمارش. */
    fun runHealthCheck() {
        viewModelScope.launch { _state.value = _state.value.copy(health = checkHealth()) }
    }

    fun openReset() {
        _state.value = _state.value.copy(resetOpen = true)
    }

    fun closeReset() {
        _state.value = _state.value.copy(resetOpen = false)
    }

    // ———————————————— برش پشتیبان‌گیری (نوشتن‌ها) ————————————————

    private fun toast(text: String) = TransactionToastUi(TransactionToastUi.nextId(), text)

    private fun post(request: BackupRequest? = null, toastText: String? = null) {
        _state.value = _state.value.copy(
            request = request ?: _state.value.request,
            toast = toastText?.let(::toast) ?: _state.value.toast,
        )
    }

    fun consumeRequest() { _state.value = _state.value.copy(request = null) }

    fun consumeToast() { _state.value = _state.value.copy(toast = null) }

    private fun launchWrite(block: suspend (BackupWriteRepository) -> Unit) {
        val repo = writes ?: return
        viewModelScope.launch { block(repo) }
    }

    private var pendingJson: Pair<BackupStamp, com.maymoney.app.domain.model.BackupJsonExport>? = null

    /** «دانلود فایل پشتیبان (JSON)» (`Ae` + `Q$`). */
    fun downloadJson() = launchWrite { repo ->
        val stamp = clock()
        val export = repo.manualBackup(stamp)
        pendingJson = stamp to export
        post(BackupRequest.SaveJson(export.filename, export.text))
    }

    /** نتیجهٔ پنجرهٔ ذخیره: [savedName] null = لغو؛ [ok] false = خطا. */
    fun jsonSaved(ok: Boolean, savedName: String?) = launchWrite { repo ->
        if (pendingAutoSave != null) {
            // B199: رونوشت پشتیبان خودکار — نه رکورد بایگانی، نه «آخرین پشتیبان‌گیری کامل» (تاریخ داده همان روز فایل است).
            pendingAutoSave = null
            if (savedName == null && ok) return@launchWrite
            post(toastText = if (ok) BackupWriteRules.TOAST_JSON_SAVED else BackupWriteRules.TOAST_JSON_FAILED)
            return@launchWrite
        }
        val (stamp, export) = pendingJson ?: return@launchWrite
        pendingJson = null
        if (savedName == null && ok) return@launchWrite
        if (!ok) { post(toastText = BackupWriteRules.TOAST_JSON_FAILED); return@launchWrite }
        val name = savedName?.takeIf { it.isNotBlank() } ?: export.filename
        repo.recordManualBackup(stamp, name, export.text.encodeToByteArray().size, export.accounts, export.documents)
        post(toastText = BackupWriteRules.TOAST_JSON_SAVED)
        refresh()
    }

    /** «دریافت فایل اکسل» (`le` + `Z$`). */
    fun downloadExcel() = launchWrite { repo ->
        val file = runCatching { repo.excelBackup(clock()) }.getOrNull()
        if (file == null) post(toastText = BackupWriteRules.TOAST_EXCEL_FAILED)
        else post(BackupRequest.Download(file), BackupWriteRules.TOAST_EXCEL)
    }

    /** «اتصال و ذخیره» / «همگام‌سازی فوری» (`handleCloudSync`). */
    fun driveSync() = launchWrite { repo ->
        val text = repo.manualBackup(clock()).text
        post(if (_state.value.driveConnected) BackupRequest.DriveSync(text) else BackupRequest.DriveConnect(text))
    }

    /** «تغییر مسیر» (`handleCloudChange`). */
    fun driveChange() = launchWrite { repo -> post(BackupRequest.DriveConnect(repo.manualBackup(clock()).text)) }

    fun driveDisconnect() { if (writes != null) post(BackupRequest.DriveDisconnect, BackupWriteRules.TOAST_DRIVE_DISCONNECTED) }

    /** میزبان پس از نوشتن موفق در فایل درایو: `hesabno:last_backup_date` و پیام. [connected] = اتصال تازه. */
    fun driveWritten(ok: Boolean, connected: Boolean) = launchWrite { repo ->
        if (!ok) { post(toastText = BackupWriteRules.TOAST_DRIVE_ERROR); refresh(); return@launchWrite }
        repo.markBackupDate(clock().createdAt)
        post(toastText = if (connected) "به گوگل درایو متصل و نسخه پشتیبان ابری ذخیره شد ✓" else BackupWriteRules.TOAST_DRIVE_SYNCED)
        refresh()
    }

    fun restoreFromDrive() { if (writes != null) post(BackupRequest.DrivePick) }

    fun restoreFromDevice() { if (writes != null) post(BackupRequest.PickFile) }

    /** B149: ابزار پارمیس بومی نیست. */
    fun parmisTool() { if (writes != null) post(toastText = BackupWriteRules.NATIVE_JSON_ONLY) }

    /** `A`: تحلیل فایل انتخاب‌شده (دستگاه یا درایو). */
    fun analyze(text: String?, fromDrive: Boolean = false) = launchWrite { repo ->
        _state.value = _state.value.copy(tab = BackupTab.RESTORE, rejected = null, preview = null, analyzing = true)
        if (text == null) {
            _state.value = _state.value.copy(analyzing = false, rejected = if (fromDrive) BackupWriteRules.DRIVE_READ_ERROR else BackupWriteRules.TOAST_ANALYZE_ERROR)
            return@launchWrite
        }
        val preview = runCatching { repo.preview(text, today().toStorageString()) }.getOrElse {
            _state.value = _state.value.copy(analyzing = false, rejected = BackupWriteRules.TOAST_ANALYZE_ERROR)
            return@launchWrite
        }
        when {
            preview == null -> _state.value = _state.value.copy(analyzing = false, rejected = BackupWriteRules.NATIVE_JSON_ONLY)
            !preview.analysis.success -> _state.value = _state.value.copy(
                analyzing = false, rejected = preview.analysis.errorMessage ?: BackupWriteRules.TOAST_NO_DOCUMENTS,
            )
            else -> {
                _state.value = _state.value.copy(
                    analyzing = false,
                    preview = BackupPreviewUi(
                        preview, text, preview.analysis.restoreMode, preview.newAccounts.map { it.name }.toSet(),
                        dateFromLabel = rangeLabel(preview.analysis.dateFrom), dateToLabel = rangeLabel(preview.analysis.dateTo),
                    ),
                )
                if (fromDrive) post(toastText = BackupWriteRules.TOAST_DRIVE_RECEIVED)
            }
        }
    }

    /** `te(from || "—")` + لایهٔ 105 (برچسب تاریخ «روز هفته، روز ماه سال»؛ امروز/دیروز نسبی). */
    private fun rangeLabel(raw: String): String =
        if (raw.isEmpty()) "—" else com.maymoney.app.domain.usecase.loans.LoanPageRules.dateLabel(raw, today().toStorageString())

    private fun editPreview(f: (BackupPreviewUi) -> BackupPreviewUi) {
        val p = _state.value.preview ?: return
        _state.value = _state.value.copy(preview = f(p))
    }

    fun setMode(mode: BackupRestoreMode) = editPreview { it.copy(mode = mode) }

    fun toggleSamples() = editPreview { it.copy(samplesOpen = !it.samplesOpen) }

    /** «کپی گزارش آنالیز» (`oe`). */
    fun copyReport() {
        val p = _state.value.preview ?: return
        post(BackupRequest.Clipboard(p.preview.report), "مشخصات ساختار دیتابیس در کلیپ‌بورد کپی شد.")
    }

    /** دکمهٔ «تأیید و …» (`Te`): همیشه پرسش صریح (جایگزینی: متن WebView؛ ادغام: B151). */
    fun apply() = launchWrite { repo ->
        val p = _state.value.preview ?: return@launchWrite
        val message = if (p.mode == BackupRestoreMode.REPLACE) {
            val (accounts, documents) = repo.counts()
            BackupWriteRules.replacePrompt(accounts, documents)
        } else BackupWriteRules.mergePrompt(p.preview.analysis.transactionsCount)
        post(BackupRequest.Confirm(message, BackupConfirmAction.APPLY_RESTORE))
    }

    fun confirmed(action: BackupConfirmAction) = launchWrite { repo ->
        when (action) {
            BackupConfirmAction.APPLY_RESTORE -> {
                val p = _state.value.preview ?: return@launchWrite
                val choice = BackupRestoreChoice(p.mode, p.create)
                val result = repo.restore(p.text, choice, clock())
                if (result.ok) {
                    _state.value = _state.value.copy(preview = null)
                    post(BackupRequest.Restart, result.message)
                } else _state.value = _state.value.copy(rejected = result.message)
            }
            BackupConfirmAction.RESET_AFTER_BACKUP -> finishReset(repo)
            BackupConfirmAction.CLOUD_RESTORE -> restoreFromCloud()
            BackupConfirmAction.CLOUD_SIGN_OUT -> {
                cloud?.unlink()
                post(toastText = CLOUD_SIGNED_OUT)
                refreshCloud()
            }
        }
    }

    private suspend fun finishReset(repo: BackupWriteRepository) {
        val r = repo.reset()
        if (r.ok) post(BackupRequest.Restart) else post(BackupRequest.Alert(r.message ?: "ریست انجام نشد."))
    }

    /** «ریست بدون پشتیبان» / «پشتیبان‌گیری و ریست برنامه» (108 `requestResetPin`). */
    fun requestReset(withBackup: Boolean) = launchWrite { repo ->
        val (lock, pin) = repo.lockState()
        if (BackupWriteRules.pinRequired(lock, pin)) _state.value = _state.value.copy(pin = BackupPinState(withBackup = withBackup))
        else authorizedReset(repo, withBackup)
    }

    fun pinInput(value: String) {
        val pin = _state.value.pin ?: return
        _state.value = _state.value.copy(pin = pin.copy(entered = BackupWriteRules.normalizePin(value)))
    }

    fun pinCancel() { _state.value = _state.value.copy(pin = null) }

    fun pinSubmit() = launchWrite { repo ->
        val pin = _state.value.pin ?: return@launchWrite
        val stored = repo.lockState().second.orEmpty()
        val error = BackupWriteRules.pinError(pin.entered, stored)
        if (error != null) { _state.value = _state.value.copy(pin = pin.copy(entered = "", error = error)); return@launchWrite }
        _state.value = _state.value.copy(pin = null)
        authorizedReset(repo, pin.withBackup)
    }

    private var resetBackupPending = false

    private suspend fun authorizedReset(repo: BackupWriteRepository, withBackup: Boolean) {
        if (!withBackup) { finishReset(repo); return }
        val stamp = clock()
        val (name, text) = runCatching { repo.beforeResetBackup(stamp.timestamp, iso(stamp.timestamp)) }.getOrNull()
            ?: run { post(BackupRequest.Alert(BackupWriteRules.RESET_BACKUP_FAILED)); return }
        resetBackupPending = true
        val record = com.maymoney.app.domain.model.ExportedFileDraft("", "", name, "json", "backup", "", stamp.timestamp, "", null, null, emptyList(), 0)
        post(BackupRequest.Download(com.maymoney.app.domain.model.ExportFile(name, BackupWriteRules.JSON_MIME, text.encodeToByteArray(), record), report = true))
    }

    /** نتیجهٔ ذخیرهٔ پشتیبان پیش از ریست در Downloads. */
    fun resetBackupSaved(ok: Boolean) {
        if (!resetBackupPending) return
        resetBackupPending = false
        post(if (ok) BackupRequest.Confirm(BackupWriteRules.RESET_BACKUP_CONFIRM, BackupConfirmAction.RESET_AFTER_BACKUP) else BackupRequest.Alert(BackupWriteRules.RESET_BACKUP_FAILED))
    }

    /** دکمهٔ 205. */
    fun restoreSafety() = launchWrite { repo ->
        val r = repo.restoreResetSafety()
        post(if (r.ok) BackupRequest.Restart else BackupRequest.Alert(r.message ?: ""))
    }

    /** «تعمیر ایمن» کلید [key] (078). */
    fun safeRepair(key: String, name: String) = launchWrite { repo ->
        val message = repo.safeRepair(key)
        if (message != null) {
            _state.value = _state.value.copy(repairMessages = _state.value.repairMessages + (key to message))
            return@launchWrite
        }
        val report = checkHealth()
        _state.value = _state.value.copy(health = report.copy(resultText = report.resultText + " — نشانگر اضافی ابتدای «$name» حذف شد."))
    }

    companion object {
        /**
         * لحظهٔ نوشتن: `Zn()` با منطقهٔ زمانی دستگاه (مثل C-9b)، `Rt()` و نام فایل `Q$` با تقویم شمسی تهران (ثانیه‌دار، رقم لاتین).
         */
        fun stampAt(millis: Long): BackupStamp {
            val fa = android.icu.util.ULocale.forLanguageTag("fa-IR-u-ca-persian")
            val device = android.icu.util.Calendar.getInstance(android.icu.util.TimeZone.getDefault(), fa).apply { timeInMillis = millis }
            val tehran = android.icu.util.Calendar.getInstance(android.icu.util.TimeZone.getTimeZone("Asia/Tehran"), fa).apply { timeInMillis = millis }
            fun two(v: Int) = v.toString().padStart(2, '0')
            val c = android.icu.util.Calendar.YEAR
            val y = tehran.get(c)
            val m = two(tehran.get(android.icu.util.Calendar.MONTH) + 1)
            val d = two(tehran.get(android.icu.util.Calendar.DAY_OF_MONTH))
            val created = com.maymoney.app.domain.usecase.exports.ExportFileRules.createdAt(
                device.get(c), device.get(android.icu.util.Calendar.MONTH) + 1, device.get(android.icu.util.Calendar.DAY_OF_MONTH),
                device.get(android.icu.util.Calendar.HOUR_OF_DAY), device.get(android.icu.util.Calendar.MINUTE),
            )
            val h = two(tehran.get(android.icu.util.Calendar.HOUR_OF_DAY))
            val file = "$y-$m-${d}_$h-${two(tehran.get(android.icu.util.Calendar.MINUTE))}-${two(tehran.get(android.icu.util.Calendar.SECOND))}"
            return BackupStamp(millis, created, "$y/$m/$d", file)
        }

        /** `new Date().toISOString()`. */
        fun iso(millis: Long): String = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
            .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(millis))

        const val CLOUD_LAST_PREFIX = "آخرین همگام‌سازی: "
        const val CLOUD_NEVER = "هنوز همگام‌سازی نشده است"
        const val CLOUD_PENDING = "تغییرهای تازه چند ثانیه بعد خودکار بالا می‌روند."
        const val CLOUD_QUEUED_OFFLINE = "اتصال به گوگل برقرار نشد؛ تغییرها در صف می‌مانند و با برگشت اینترنت/VPN خودکار بالا می‌روند."
        const val CLOUD_ONLY_INSTALLED = "ورود با گوگل فقط در نسخهٔ نصبی برنامه فعال است."
        const val CLOUD_UPLOADED = "با گوگل درایو همگام‌سازی شد ✓"
        const val CLOUD_EMPTY = "هنوز داده‌ای برای پشتیبان ابری نیست."
        const val CLOUD_NO_BACKUPS = "در این حساب گوگل پشتیبان ابری‌ای پیدا نشد."
        const val CLOUD_SIGNED_OUT = "از حساب گوگل خارج شدید؛ پشتیبان‌های ابری حفظ شدند."
        const val CLOUD_ENCRYPT_ON = "رمزگذاری پشتیبان ابری روشن شد ✓ این گذرواژه را جایی امن نگه دارید؛ بی آن بازیابی ممکن نیست."
        const val CLOUD_ENCRYPT_OFF = "رمزگذاری پشتیبان ابری خاموش شد."
        const val CLOUD_SIGN_OUT_PROMPT =
            "از حساب گوگل خارج می‌شوید و همگام‌سازی خودکار متوقف می‌شود. پشتیبان‌های ذخیره‌شده در گوگل درایو پاک نمی‌شوند. ادامه می‌دهید؟"

        /** پرسش پس از ورود با گوگل وقتی ابر پشتیبان دارد. */
        fun cloudRestorePrompt(count: Int, latestName: String): String {
            val date = com.maymoney.app.domain.usecase.backup.BackupNameRules.dateOf(latestName)
            val time = com.maymoney.app.domain.usecase.backup.BackupNameRules.timeOf(latestName)
            val when_ = if (date != null && time != null) " (آخرین: ${Numbers.toPersianDigits("$date $time")})" else ""
            return "در این حساب ${Numbers.toPersianDigits(count.toString())} پشتیبان ابری هست$when_. آخرین پشتیبان بازیابی شود؟ " +
                "پس از آنالیز، «جایگزینی کامل» یا «ادغام» را انتخاب می‌کنید."
        }

        const val AUTO_LAST_PREFIX = "آخرین پشتیبان خودکار: "
        const val AUTO_NONE = "هنوز پشتیبان خودکاری گرفته نشده است"
        const val AUTO_READ_FAILED = "فایل پشتیبان خودکار خوانده نشد."

        /** «۴۲ کیلوبایت» (کمتر از ۱ ⇒ ۱). */
        fun sizeText(bytes: Long): String = Numbers.toPersianDigits(((bytes + 1023) / 1024).coerceAtLeast(1).toString()) + " کیلوبایت"

        const val DRIVE_DESCRIPTION =
            "ذخیره مستقیم در حساب جیمیل (گوگل درایو)؛ با تعویض گوشی یا نصب مجدد، تمام اطلاعات از فضای ابری برمی‌گردد."
    }
}
