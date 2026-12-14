package com.juguito.juguitoreader.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DailyReadingMigrationTest {
    @Test
    fun migrationPreservesTotalsAndOnlyWeightsDaysWithRecordedSpeed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .callback(object : SupportSQLiteOpenHelper.Callback(15) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("""
                        CREATE TABLE daily_reading (
                            book_id INTEGER NOT NULL, date TEXT NOT NULL, time_spent_millis INTEGER NOT NULL,
                            reached_percentage REAL NOT NULL, reading_speed INTEGER NOT NULL,
                            PRIMARY KEY(book_id, date)
                        )
                    """.trimIndent())
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build()
        FrameworkSQLiteOpenHelperFactory().create(config).use { helper ->
            val db = helper.writableDatabase
            db.execSQL("INSERT INTO daily_reading VALUES (1, '2026-01-01', 600000, 45, 230), (2, '2026-01-01', 900000, 0, 0)")
            JuguitoReaderDatabase.MIGRATION_15_16.migrate(db)
            db.query("SELECT time_spent_millis, measured_millis, reading_speed, reached_percentage FROM daily_reading ORDER BY book_id").use {
                assertThat(it.count).isEqualTo(2)
                assertThat(it.moveToFirst()).isTrue()
                assertThat(it.getLong(0)).isEqualTo(600_000L)
                assertThat(it.getLong(1)).isEqualTo(600_000L)
                assertThat(it.getInt(2)).isEqualTo(230)
                assertThat(it.getFloat(3)).isEqualTo(45f)
                assertThat(it.moveToNext()).isTrue()
                assertThat(it.getLong(0)).isEqualTo(900_000L)
                assertThat(it.getLong(1)).isEqualTo(0L)
            }
        }
    }
}
