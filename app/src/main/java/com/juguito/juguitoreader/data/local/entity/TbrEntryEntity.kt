package com.juguito.juguitoreader.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tbr_entries")
data class TbrEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val title: String,
    val author: String,
    val series: String,
    val genre: String,
    @ColumnInfo(name = "cover_name") val coverName: String?
)
