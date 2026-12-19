package com.rote.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "entries")
data class Entry(
    @PrimaryKey val date: String, // 'yyyy-MM-dd', device local date
    val content: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
