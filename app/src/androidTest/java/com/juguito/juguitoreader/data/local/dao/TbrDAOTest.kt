package com.juguito.juguitoreader.data.local.dao

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.data.local.JuguitoReaderDatabase
import com.juguito.juguitoreader.data.local.entity.BookEntity
import com.juguito.juguitoreader.data.repository.TbrRepositoryImpl
import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.utils.FileUtils
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test

class TbrDAOTest {
    @Test
    fun coverSurvivesEditsAndOnlyPrivateCopiesAreDeleted() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, JuguitoReaderDatabase::class.java).build()
        val source = FileUtils.createTempImageFile(context)
        try {
            val bitmap = Bitmap.createBitmap(10, 15, Bitmap.Config.ARGB_8888)
            source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileUtils.getUriForFile(context, source).toString()
            val repository = TbrRepositoryImpl(database.tbrDAO, context)
            val entries = repository.observeEntries()
            repository.save(TbrEntry(title = "Dune", coverUrl = uri))
            val entry = entries.first().single()
            val first = File(checkNotNull(entry.coverUrl))
            assertThat(first.readBytes()).isEqualTo(source.readBytes())
            assertThat(database.tbrDAO.coverNames()).containsExactly(first.name)
            repository.save(entry.copy(author = "Herbert"))
            assertThat(entries.first().single().coverUrl).isEqualTo(first.path)
            repository.save(entry.copy(coverUrl = uri))
            assertThat(first.exists()).isFalse()
            val second = File(checkNotNull(entries.first().single().coverUrl))
            repository.save(entry.copy(coverUrl = null))
            assertThat(second.exists()).isFalse()
            repository.save(entry.copy(coverUrl = uri))
            val third = File(checkNotNull(entries.first().single().coverUrl))
            repository.remove(entry.id)
            assertThat(third.exists()).isFalse()
            assertThat(source.exists()).isTrue()
        } finally {
            source.delete()
            database.close()
        }
    }

    @Test
    fun migrationAndManualRemovalPreserveLibraryBookWithSameTitle() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), JuguitoReaderDatabase::class.java
        ).build()
        try {
            val book = BookEntity(id = 1, title = "Dune", author = "Herbert", isPhysical = true, createdAt = 0L)
            database.bookDAO.insertBook(book)
            // Recreate the v16 layout in this isolated database before applying the production migration.
            val db = database.openHelper.writableDatabase
            db.execSQL("DROP TABLE tbr_entries")
            JuguitoReaderDatabase.MIGRATION_16_17.migrate(db)
            db.execSQL("INSERT INTO tbr_entries (title, author, series, genre) VALUES ('Dune', '', '', '')")
            JuguitoReaderDatabase.MIGRATION_17_18.migrate(db)
            val repository = TbrRepositoryImpl(database.tbrDAO, ApplicationProvider.getApplicationContext())
            val entries = repository.observeEntries()
            val original = entries.first().single()
            assertThat(original.title).isEqualTo("Dune")
            assertThat(original.coverUrl).isNull()
            val edited = original.copy(author = "Herbert", series = "Dune", genre = "SF")
            repository.save(edited)
            repository.save(TbrEntry(title = "Dune"))
            val both = entries.first()
            assertThat(both).hasSize(2)
            assertThat(both.last()).isEqualTo(edited)
            repository.remove(original.id)
            assertThat(entries.first()).containsExactly(both.first())
            assertThat(database.bookDAO.getBookById(1)?.book).isEqualTo(book)
        } finally {
            database.close()
        }
    }
}
