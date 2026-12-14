package com.maymoney.app.domain.model

/** نوع JSON یک فیلد فایل پشتیبان (یا نبودِ آن، `undefined` در JS). */
enum class BackupFieldKind { ABSENT, NULL, BOOLEAN, NUMBER, STRING, ARRAY, OBJECT }
