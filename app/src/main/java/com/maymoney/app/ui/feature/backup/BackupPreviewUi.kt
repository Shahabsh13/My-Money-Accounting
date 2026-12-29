package com.maymoney.app.ui.feature.backup

import com.maymoney.app.domain.model.BackupFilePreview
import com.maymoney.app.domain.model.BackupRestoreMode

/**
 * پنل «سپر سلامت فایل: ساختار فایل سالم و معتبر است ✓» پس از تحلیل: [preview] نتیجه، [text] متن فایل، [mode] (`W`)، [create] (`ae`)،
 * [map] (`ne`)، [groups] (`H`) و [samplesOpen] (`Q`).
 */
data class BackupPreviewUi(
    val preview: BackupFilePreview,
    val text: String,
    val mode: BackupRestoreMode,
    val create: Set<String>,
    val map: Map<String, String> = emptyMap(),
    val groups: Map<String, String> = emptyMap(),
    val samplesOpen: Boolean = false,
)
