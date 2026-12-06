package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.LegacyId

/** ساخت [LegacyId] از دو ستون Room (متن + نوع)؛ اگر متن نباشد null. */
internal fun legacyIdOf(text: String?, isNumber: Boolean?): LegacyId? =
    text?.let { LegacyId(it, isNumber == true) }
