package com.maymoney.app.nativepreview

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.repository.DevicePreferenceRepository
import com.maymoney.app.domain.usecase.backup.BackupWriteRules
import com.maymoney.app.ui.feature.backup.BackupActionCallbacks
import com.maymoney.app.ui.feature.backup.BackupRequest
import com.maymoney.app.ui.feature.backup.BackupScreen
import com.maymoney.app.ui.feature.backup.BackupUnwiredAction
import com.maymoney.app.ui.feature.backup.BackupViewModel
import com.maymoney.app.ui.feature.onboarding.OnboardingRestoreRequest
import com.maymoney.app.ui.feature.onboarding.OnboardingViewModel
import com.maymoney.app.domain.usecase.onboarding.OnboardingRules
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * برش پشتیبان‌گیری (نسخهٔ نصبی، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸): پنجرهٔ «پشتیبان‌گیری و بازیابی داده‌ها» با همهٔ دکمه‌ها وصل و کارهای
 * میزبان اندروید درست مثل `MainActivity`/`HnBridge` WebView — بی هیچ رمز یا حساب گوگل (فقط پنجره‌های سیستم):
 * - «دانلود فایل پشتیبان (JSON)»: پنجرهٔ ذخیرهٔ سیستم (`saveManualBackup` = `ACTION_CREATE_DOCUMENT`)؛ رکورد بایگانی فقط پس از ذخیره.
 * - اکسل و پشتیبان پیش از ریست: «Downloads» ([ExportDownloads]).
 * - گوگل درایو: «اتصال و ذخیره» = پنجرهٔ ساخت فایل با شروع از ریشهٔ درایو و مجوز ماندگار (`connectCloudDrive`)، «همگام‌سازی» = نوشتن
 *   در همان فایل (`syncToCloudDrive`؛ شکست ⇒ اتصال دوباره مثل `handleCloudSync`)، «قطع» = پاک کردن `hesabno_cloud_prefs`،
 *   «انتخاب از درایو» = انتخابگر برنامهٔ درایو (`pickCloudBackupToRestore`) یا پنجرهٔ «گوگل درایو در دسترس نیست».
 * - انتخاب فایل دستگاه (`ACTION_OPEN_DOCUMENT`)، پرسش/هشدار سیستم (`onJsConfirm` «بله»/«انصراف»، `onJsAlert` «باشه»)، کلیپ‌بورد و
 *   شروع دوبارهٔ کامل برنامه پس از بازیابی/ریست (`__hesabnoSoftReload`).
 */
@Composable
internal fun BackupHost(
    vm: BackupViewModel,
    prefs: DevicePreferenceRepository,
    onClose: () -> Unit,
    onOpenExported: () -> Unit,
    onToast: (TransactionToastUi) -> Unit,
) {
    val state by vm.state.collectAsState()
    BackupEffects(vm, prefs, onToast)
    BackHandler {
        when {
            state.pin != null -> vm.pinCancel()
            state.resetOpen -> vm.closeReset()
            else -> onClose()
        }
    }
    BackupScreen(
        state = state,
        onClose = onClose,
        onOpenExportedFiles = onOpenExported,
        onTab = vm::selectTab,
        onHealthCheck = vm::runHealthCheck,
        onOpenReset = vm::openReset,
        onCloseReset = vm::closeReset,
        onUnwired = { action ->
            when (action) {
                BackupUnwiredAction.DRIVE_CONNECT, BackupUnwiredAction.DRIVE_SYNC -> vm.driveSync()
                BackupUnwiredAction.DRIVE_CHANGE -> vm.driveChange()
                BackupUnwiredAction.DRIVE_DISCONNECT -> vm.driveDisconnect()
                BackupUnwiredAction.DOWNLOAD_JSON -> vm.downloadJson()
                BackupUnwiredAction.DOWNLOAD_EXCEL -> vm.downloadExcel()
                BackupUnwiredAction.PARMIS_TOOL -> vm.parmisTool()
                BackupUnwiredAction.RESTORE_FROM_DRIVE -> vm.restoreFromDrive()
                BackupUnwiredAction.RESTORE_FROM_DEVICE -> vm.restoreFromDevice()
                BackupUnwiredAction.BACKUP_AND_RESET -> vm.requestReset(withBackup = true) // لایهٔ ریست مثل 108 زیر پنجرهٔ PIN می‌ماند
                BackupUnwiredAction.RESET_WITHOUT_BACKUP -> vm.requestReset(withBackup = false)
                BackupUnwiredAction.SAFE_REPAIR -> Unit
            }
        },
        actions = BackupActionCallbacks(
            onCopyReport = vm::copyReport,
            onMode = vm::setMode,
            onToggleSamples = vm::toggleSamples,
            onApply = vm::apply,
            onPinInput = vm::pinInput,
            onPinCancel = vm::pinCancel,
            onPinSubmit = vm::pinSubmit,
            onRestoreSafety = vm::restoreSafety,
            onSafeRepair = vm::safeRepair,
            // B199 پشتیبان خودکار روزانه.
            onAutoToggle = vm::toggleAuto,
            onAutoRestore = vm::restoreAuto,
            onAutoSave = vm::saveAuto,
            // N20 همگام‌سازی گوگل (ورود و پنجرهٔ گذرواژه در CloudEffects.kt).
            onCloudSignIn = vm::cloudSignIn,
            onCloudSync = vm::cloudSyncNow,
            onCloudSignOut = vm::cloudSignOut,
            onCloudEncrypt = vm::cloudToggleEncryption,
            onCloudRestore = { vm.restoreFromCloud() },
        ),
    )
}

@Composable
private fun BackupEffects(vm: BackupViewModel, prefs: DevicePreferenceRepository, onToast: (TransactionToastUi) -> Unit) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()
    LaunchedEffect(state.toast?.id) { state.toast?.let { onToast(it); vm.consumeToast() } }

    val saveJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BackupWriteRules.JSON_MIME)) { uri ->
        val req = pendingSave
        pendingSave = null
        if (uri == null || req == null) { vm.jsonSaved(ok = true, savedName = null); return@rememberLauncherForActivityResult }
        val ok = DriveFiles.write(context, uri, req.text)
        vm.jsonSaved(ok, if (ok) DriveFiles.displayName(context, uri, req.filename) else null)
    }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.analyze(DriveFiles.read(context, uri))
    }
    val driveCreate = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        val payload = pendingDrivePayload
        pendingDrivePayload = null
        if (result.resultCode != Activity.RESULT_OK || uri == null || payload == null) return@rememberLauncherForActivityResult
        DriveFiles.persist(context, prefs, uri)
        vm.driveWritten(DriveFiles.writeDrive(context, prefs, uri, payload), connected = true)
    }
    val drivePick = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) vm.analyze(DriveFiles.read(context, uri), fromDrive = true)
    }

    LaunchedEffect(state.request) {
        val request = state.request ?: return@LaunchedEffect
        vm.consumeRequest()
        when (request) {
            is BackupRequest.SaveJson -> {
                pendingSave = request
                runCatching { saveJson.launch(request.filename) }.onFailure { pendingSave = null; vm.jsonSaved(false, null) }
            }
            is BackupRequest.Download -> {
                val ok = withContext(Dispatchers.IO) { ExportDownloads.write(context, request.file) }
                ExportDownloads.toast(context, request.file.filename, ok)
                if (request.report) vm.resetBackupSaved(ok)
            }
            BackupRequest.PickFile -> runCatching { pickFile.launch(arrayOf("*/*")) }
            is BackupRequest.DriveConnect -> {
                pendingDrivePayload = request.payload
                runCatching { driveCreate.launch(DriveFiles.createIntent()) }.onFailure {
                    pendingDrivePayload = null
                    Toast.makeText(context, BackupWriteRules.TOAST_DRIVE_PICKER, Toast.LENGTH_SHORT).show()
                }
            }
            is BackupRequest.DriveSync -> {
                val uri = DriveFiles.savedUri(prefs)
                if (uri != null && DriveFiles.writeDrive(context, prefs, uri, request.payload)) {
                    Toast.makeText(context, BackupWriteRules.TOAST_DRIVE_SYNC_NATIVE, Toast.LENGTH_SHORT).show()
                    vm.driveWritten(true, connected = false)
                } else {
                    pendingDrivePayload = request.payload
                    runCatching { driveCreate.launch(DriveFiles.createIntent()) }.onFailure { pendingDrivePayload = null }
                }
            }
            BackupRequest.DriveDisconnect -> { DriveFiles.disconnect(prefs); vm.refresh() }
            BackupRequest.DrivePick -> {
                val intent = DriveFiles.pickIntent()
                if (intent.resolveActivity(context.packageManager) != null) {
                    runCatching { drivePick.launch(intent) }.onFailure { DriveFiles.websiteFallback(context) }
                } else {
                    DriveFiles.websiteFallback(context)
                }
            }
            is BackupRequest.Confirm -> AlertDialog.Builder(context)
                .setMessage(request.message)
                .setPositiveButton("بله") { _, _ -> vm.confirmed(request.action) }
                .setNegativeButton("انصراف", null)
                .setCancelable(false)
                .show()
            is BackupRequest.Alert -> AlertDialog.Builder(context).setMessage(request.message).setPositiveButton("باشه", null).setCancelable(false).show()
            is BackupRequest.Clipboard -> runCatching {
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("گزارش آنالیز", request.text))
            }
            BackupRequest.Restart -> AppRestart.restart(context)
            is BackupRequest.CloudPassphrase -> CloudPassphraseDialog.show(context, request.forRestore, request.wrong) {
                vm.cloudPassphraseEntered(request.forRestore, it)
            }
        }
    }
}

private var pendingSave: BackupRequest.SaveJson? = null
private var pendingDrivePayload: String? = null

/** بازیابی اجرای اول (217): «بازیابی از گوگل درایو» = فایل متصل، وگرنه انتخابگر درایو یا پیام/پرسش سایت درایو؛ «انتخاب فایل». */
@Composable
internal fun OnboardingRestoreEffects(vm: OnboardingViewModel, prefs: DevicePreferenceRepository) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.restoreText(DriveFiles.read(context, uri) ?: "")
    }
    val drivePick = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) vm.restoreText(DriveFiles.read(context, uri) ?: "")
    }
    LaunchedEffect(state.restoreRequest) {
        val request = state.restoreRequest ?: return@LaunchedEffect
        vm.consumeRestoreRequest()
        when (request) {
            OnboardingRestoreRequest.FILE -> runCatching { pickFile.launch(arrayOf("*/*")) }
            OnboardingRestoreRequest.DRIVE -> {
                val direct = DriveFiles.savedUri(prefs)?.let { DriveFiles.read(context, it) }
                if (!direct.isNullOrBlank()) {
                    vm.restoreText(direct)
                    return@LaunchedEffect
                }
                val intent = DriveFiles.pickIntent()
                if (intent.resolveActivity(context.packageManager) != null && runCatching { drivePick.launch(intent) }.isSuccess) return@LaunchedEffect
                vm.restoreText(null, OnboardingRules.RESTORE_DRIVE_WEBSITE)
                AlertDialog.Builder(context)
                    .setMessage(OnboardingRules.RESTORE_DRIVE_CONFIRM)
                    .setPositiveButton("بله") { _, _ -> DriveFiles.openDriveSite(context) }
                    .setNegativeButton("انصراف", null)
                    .show()
            }
        }
    }
}

/**
 * کارهای فایل/درایو با همان کلیدها و رفتار `MainActivity` (`hesabno_cloud_prefs`). از فاز D (D-1) اتصال در `device_preferences`
 * پایگاه Native ([DevicePreferenceRepository]) نگه داشته می‌شود، نه SharedPreferences.
 */
internal object DriveFiles {
    private const val KEY_URI = DevicePreferenceKey.CLOUD_DRIVE_URI
    private const val KEY_NAME = DevicePreferenceKey.CLOUD_DRIVE_NAME
    private const val KEY_LAST_SYNC = DevicePreferenceKey.CLOUD_DRIVE_LAST_SYNC

    fun createIntent(): Intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = BackupWriteRules.JSON_MIME
        putExtra(Intent.EXTRA_TITLE, BackupWriteRules.DRIVE_FILE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse("content://com.google.android.apps.docs.storage/root"))
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
    }

    fun pickIntent(): Intent = Intent(Intent.ACTION_GET_CONTENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "*/*"
        setPackage("com.google.android.apps.docs")
        putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/plain", "application/octet-stream"))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    fun persist(context: Context, prefs: DevicePreferenceRepository, uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }.recoverCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        prefs.put(mapOf(KEY_URI to uri.toString(), KEY_NAME to displayName(context, uri, BackupWriteRules.DRIVE_FILE)))
    }

    fun savedUri(prefs: DevicePreferenceRepository): Uri? =
        prefs.get(KEY_URI)?.takeIf { it.isNotEmpty() }?.let { runCatching { Uri.parse(it) }.getOrNull() }

    fun disconnect(prefs: DevicePreferenceRepository) {
        prefs.remove(listOf(KEY_URI, KEY_NAME, KEY_LAST_SYNC))
    }

    /** `writeCloudDriveUri`: نوشتن («wt») و برچسب `yyyy/MM/dd HH:mm` آخرین همگام‌سازی. */
    fun writeDrive(context: Context, prefs: DevicePreferenceRepository, uri: Uri, payload: String): Boolean {
        if (payload.isBlank()) return false
        val ok = runCatching {
            val out = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull() ?: context.contentResolver.openOutputStream(uri)
            out?.use { it.write(payload.toByteArray(Charsets.UTF_8)); it.flush() } != null
        }.getOrDefault(false)
        if (ok) {
            val stamp = java.text.SimpleDateFormat("yyyy/MM/dd HH:mm", java.util.Locale.US).format(java.util.Date())
            prefs.put(mapOf(KEY_LAST_SYNC to stamp))
        }
        return ok
    }

    fun write(context: Context, uri: Uri, text: String): Boolean = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
    }.getOrDefault(false)

    fun read(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
    }.getOrNull()

    fun displayName(context: Context, uri: Uri, fallback: String): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0)?.trim()?.takeIf { it.isNotEmpty() } else null
        }
    }.getOrNull() ?: fallback

    fun openDriveSite(context: Context) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://drive.google.com/"))) }.onFailure {
            Toast.makeText(context, "مرورگر در دسترس نیست؛ نشانی drive.google.com را در مرورگر باز کنید", Toast.LENGTH_SHORT).show()
        }
    }

    /** `showCloudDriveWebsiteFallback`. */
    fun websiteFallback(context: Context) {
        AlertDialog.Builder(context)
            .setTitle(BackupWriteRules.DRIVE_UNAVAILABLE_TITLE)
            .setMessage(BackupWriteRules.DRIVE_UNAVAILABLE_TEXT)
            .setPositiveButton("باز کردن سایت درایو") { _, _ -> openDriveSite(context) }
            .setNegativeButton("بازگشت", null)
            .show()
    }
}

/** شروع دوبارهٔ کامل برنامه پس از بازیابی/ریست (همه‌چیز از پایگاه از نو خوانده می‌شود؛ نسخهٔ نصبی: اجرای اول/قفل دوباره بررسی). */
internal object AppRestart {
    fun restart(context: Context) {
        val activity = context as? Activity ?: return
        val intent = Intent(activity, activity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        activity.startActivity(intent)
        activity.finish()
        Runtime.getRuntime().exit(0)
    }
}
