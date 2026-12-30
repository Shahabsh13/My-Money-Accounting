package com.maymoney.app.domain.model

/** بانکی از حساب‌های بانکی کاربر که کتابخانهٔ پیامک می‌شناسد (B179): [key] کلید تطبیق، [name] نام کتابخانه، [catalogId] شناسهٔ کتابخانه. */
data class SmsSampleBank(val key: String, val name: String, val catalogId: String)
