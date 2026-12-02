package com.juguito.juguitoreader.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.juguito.juguitoreader.domain.enums.ProgressUnit

@Entity(
    tableName = "reading_progress",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["book_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["book_id"])
    ]
)
data class ReadingProgressEntity (
    @ColumnInfo(name = "book_id") @PrimaryKey val bookId: Int,
    @ColumnInfo(name = "progress_unit") val progressUnit: ProgressUnit,
    @ColumnInfo(name = "total_value") val totalValue: Int?,
    @ColumnInfo(name = "current_value") val currentValue: Int?,
    @ColumnInfo(name = "scroll_position") val scrollPosition: Float,
    @ColumnInfo(name = "last_read_at") val lastReadAt: Long
)