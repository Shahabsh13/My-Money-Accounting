package com.maymoney.app.data.mapper.json

import kotlinx.serialization.json.Json

/** پیکربندی JSON مشترک برای خواندن دادهٔ نسخهٔ WebView؛ فقط JsonElement، بدون پلاگین serialization. */
val LegacyJson: Json = Json { ignoreUnknownKeys = true }
