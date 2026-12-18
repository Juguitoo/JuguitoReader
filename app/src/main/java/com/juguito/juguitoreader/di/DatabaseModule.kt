package com.juguito.juguitoreader.di

import android.app.Application
import androidx.room.Room
import com.juguito.juguitoreader.data.local.JuguitoReaderDatabase
import com.juguito.juguitoreader.data.local.dao.BookDAO
import com.juguito.juguitoreader.data.local.dao.BookmarkDAO
import com.juguito.juguitoreader.data.local.dao.DailyReadingDAO
import com.juguito.juguitoreader.data.local.dao.FolderDAO
import com.juguito.juguitoreader.data.local.dao.GenreDAO
import com.juguito.juguitoreader.data.local.dao.ReadingProgressDAO
import com.juguito.juguitoreader.data.local.dao.TbrDAO
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideJuguitoDatabase(app: Application): JuguitoReaderDatabase {
        return Room.databaseBuilder(
            app,
            JuguitoReaderDatabase::class.java,
            "juguito_db"
        )
            .addMigrations(
                JuguitoReaderDatabase.MIGRATION_6_7,
                JuguitoReaderDatabase.MIGRATION_7_8,
                JuguitoReaderDatabase.MIGRATION_8_9,
                JuguitoReaderDatabase.MIGRATION_9_10,
                JuguitoReaderDatabase.MIGRATION_10_11,
                JuguitoReaderDatabase.MIGRATION_11_12,
                JuguitoReaderDatabase.MIGRATION_12_13,
                JuguitoReaderDatabase.MIGRATION_13_14,
                JuguitoReaderDatabase.MIGRATION_14_15,
                JuguitoReaderDatabase.MIGRATION_15_16,
                JuguitoReaderDatabase.MIGRATION_16_17,
                JuguitoReaderDatabase.MIGRATION_17_18
            )
            .build()
    }

    @Provides
    @Singleton
    fun provideBookDao(database: JuguitoReaderDatabase): BookDAO{
        return database.bookDAO
    }

    @Provides
    @Singleton
    fun provideFolderDao(database: JuguitoReaderDatabase): FolderDAO{
        return database.folderDAO
    }

    @Provides
    @Singleton
    fun provideGenreDao(database: JuguitoReaderDatabase): GenreDAO{
        return database.genreDAO
    }

    @Provides
    @Singleton
    fun provideReadingProgressDao(database: JuguitoReaderDatabase): ReadingProgressDAO {
        return database.readingProgressDAO
    }

    @Provides
    @Singleton
    fun provideDailyReadingDao(database: JuguitoReaderDatabase): DailyReadingDAO {
        return database.dailyReadingDAO
    }

    @Provides
    @Singleton
    fun provideBookmarkDao(database: JuguitoReaderDatabase): BookmarkDAO {
        return database.bookmarkDAO
    }

    @Provides
    @Singleton
    fun provideTbrDao(database: JuguitoReaderDatabase): TbrDAO = database.tbrDAO
}
