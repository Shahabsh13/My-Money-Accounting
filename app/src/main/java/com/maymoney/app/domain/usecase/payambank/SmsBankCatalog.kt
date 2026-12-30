package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.SmsBankProfile

/**
 * فهرست بانک‌های کتابخانهٔ پیامک آفلاین WebView (`HnBankSmsSamples`، `src/data/bank-sms-samples.js`) به همان ترتیب؛ آزمون
 * `BankSmsParserTest` آن را با fixture تولیدشده از کد واقعی مقایسه می‌کند تا از WebView عقب نیفتد.
 */
object SmsBankCatalog {
    val banks: List<SmsBankProfile> = listOf(
        SmsBankProfile("ayandeh", "بانک آینده", listOf("آینده"), listOf("AYANDEH", "AyandehBank", "+98200040")),
        SmsBankProfile("blu", "بلوبانک", listOf("بلوبانک", "بلو", "بلوبانک"), listOf("BLUBANK", "blubank", "+982000021", "+989999987641")),
        SmsBankProfile("keshavarzi", "بانک کشاورزی", listOf("کشاورزی"), listOf("KESHAVARZI", "AgriBank", "+98200016")),
        SmsBankProfile("mellat", "بانک ملت", listOf("ملت"), listOf("MELLAT", "Mellat", "+98200000", "Bank Mellat")),
        SmsBankProfile("melli", "بانک ملی ایران", listOf("ملی ایران", "ملی"), listOf("BMI", "MELLI", "BankMelli", "+9820000", "700717")),
        SmsBankProfile("parsian", "بانک پارسیان", listOf("پارسیان"), listOf("PARSIAN", "ParsianBank", "+98200020", "PARSIANBANK")),
        SmsBankProfile("pasargad", "بانک پاسارگاد", listOf("پاسارگاد"), listOf("PASARGAD", "BPI", "+981000900", "B.Pasargad")),
        SmsBankProfile("postbank", "پست بانک ایران", listOf("پست بانک ایران", "پست بانک"), listOf("POSTBANK", "PostBank", "+98200025")),
        SmsBankProfile("refah", "بانک رفاه کارگران", listOf("رفاه کارگران"), listOf("REFAH", "BankRefah", "+98200022")),
        SmsBankProfile("resalat", "بانک قرض‌الحسنه رسالت", listOf("قرض‌الحسنه رسالت", "رسالت"), listOf("RESALAT", "RQBank", "+98200030", "ResalatBank")),
        SmsBankProfile("saderat", "بانک صادرات ایران", listOf("صادرات ایران"), listOf("SADERAT", "BSI", "+98200019")),
        SmsBankProfile("saman", "بانک سامان", listOf("سامان"), listOf("SAMAN", "SamanBank", "+9820008")),
        SmsBankProfile("sepah", "بانک سپه", listOf("سپه"), listOf("SEPAH", "BankSepah", "+9820004")),
        SmsBankProfile("shahr", "بانک شهر", listOf("شهر"), listOf("SHAHR", "ShahrBank", "+98200028")),
        SmsBankProfile("tejarat", "بانک تجارت", listOf("تجارت"), listOf("TEJARAT", "TejaratBank", "+98200021")),
        SmsBankProfile("mehr-iran", "بانک قرض‌الحسنه مهر ایران", listOf("مهر ایران"), listOf("B.QMEHRIRAN")),
        SmsBankProfile("khavarmianeh", "بانک خاورمیانه", listOf("خاورمیانه"), listOf("KH M BANK")),
        SmsBankProfile("maskan", "بانک مسکن", listOf("مسکن"), listOf("MASKAN", "MaskanBank", "BankMaskan", "+98200014")),
        SmsBankProfile("eghtesad-novin", "بانک اقتصاد نوین", listOf("اقتصاد نوین"), listOf("EN Bank", "ENBank", "ENBANK", "+98200055")),
        SmsBankProfile("sina", "بانک سینا", listOf("سینا"), listOf("SINA", "SinaBank", "BankSina", "+98200059")),
        SmsBankProfile("dey", "بانک دی", listOf("بانک دی"), listOf("DAY", "DayBank", "DAYBANK", "+98200066")),
        SmsBankProfile("gardeshgari", "بانک گردشگری", listOf("گردشگری"), listOf("GARDESHGARI", "TourismBank", "+98200064")),
        SmsBankProfile("vpod", "ویپاد", listOf("ویپاد", "ترابانک پاسارگاد"), listOf("Vpod", "VPOD", "vpod")),
    )

    /**
     * دریافت با برنامهٔ بسته (B179، رفتار تازه): همان فهرست با شماره‌فرستنده‌هایی که کاربر برای بانک‌ها گذاشته ([extra]: فرستنده ⇒
     * شناسهٔ بانک)، تا `identify` پیامک آن فرستنده را به همان بانک نسبت دهد. [extra] خالی ⇒ همین فهرست.
     */
    fun withSenders(extra: Map<String, String>): List<SmsBankProfile> {
        if (extra.isEmpty()) return banks
        return banks.map { b ->
            val more = extra.filter { it.value == b.id }.keys.filter { s -> b.senders.none { it.equals(s, ignoreCase = true) } }
            if (more.isEmpty()) b else b.copy(senders = b.senders + more)
        }
    }

    /** `HnBankSmsLibrary.names()`: «بانک‌های دارای نمونهٔ داخلی». */
    val names: List<String> get() = banks.map { it.name }
}
