package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.Shortcut]؛ شناسه‌های عدد/رشته با ستون `...IsNumber` نوعشان را نگه می‌دارند. */
@Entity(tableName = "shortcuts", indices = [Index("position"), Index("jsId")])
data class ShortcutEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val name: String?,
    val type: String?,
    val amount: String?,
    val fromAccount: String?,
    val toAccount: String?,
    val project: String?,
    val familyMember: String?,
    val description: String?,
    val enabled: Boolean?,
    val extraJson: String?,
)
