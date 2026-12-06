package com.maymoney.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.Account]؛ شناسه‌های عدد/رشته با ستون `...IsNumber` نوعشان را نگه می‌دارند. */
@Entity(tableName = "accounts", indices = [Index("sourceKey", "position"), Index("jsId")])
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val sourceKey: String,
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    @ColumnInfo(name = "accountGroup") val group: String?,
    val code: String?,
    val name: String?,
    val picture: String?,
    val parentId: String?,
    val parentIdIsNumber: Boolean?,
    val active: Boolean?,
    val pinned: Boolean?,
    val system: Boolean?,
    val locked: Boolean?,
    val initialBalance: Long?,
    val nature: String?,
    val extraJson: String?,
)
