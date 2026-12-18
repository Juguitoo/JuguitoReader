package com.juguito.juguitoreader.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import androidx.core.net.toUri
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.data.local.dao.TbrDAO
import com.juguito.juguitoreader.domain.exception.JuguitoException
import com.juguito.juguitoreader.utils.FileUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import com.juguito.juguitoreader.data.mapper.toDomain
import com.juguito.juguitoreader.data.mapper.toEntity
import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.domain.repository.TbrRepository
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private val coverPattern = Regex("cover_tbr_[a-f0-9-]{36}")

internal fun Context.tbrCoverFile(name: String?): File? =
    name?.takeIf(coverPattern::matches)?.let { File(filesDir, it) }

class TbrRepositoryImpl @Inject constructor(
    private val dao: TbrDAO,
    @ApplicationContext private val context: Context
) : TbrRepository {
    override fun observeEntries() = dao.observeEntries().map { rows ->
        rows.map { it.toDomain(context.tbrCoverFile(it.coverName)?.absolutePath) }
    }

    override suspend fun save(entry: TbrEntry) = withContext(Dispatchers.IO) {
        val old = if (entry.id == 0L) null else context.tbrCoverFile(dao.coverName(entry.id))
        val cover = when (entry.coverUrl) {
            null -> null
            old?.absolutePath -> old
            else -> copyCover(entry.coverUrl)
        }
        // Finish the file/row handoff even if navigation cancels the caller.
        withContext(NonCancellable) {
            try {
                val row = entry.toEntity(cover?.name)
                if (entry.id == 0L) dao.insert(row) else check(dao.update(row) == 1)
            } catch (e: Exception) {
                if (cover != old) cover?.delete()
                throw e
            }
            if (old != cover) old?.delete()
            Unit
        }
    }

    private fun copyCover(source: String): File {
        val file = File(context.filesDir, "cover_tbr_${UUID.randomUUID()}")
        try {
            val uri = source.toUri()
            require(uri.scheme == "content")
            checkNotNull(context.contentResolver.openInputStream(uri)).use { FileUtils.writeBounded(it, file) }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            check(bounds.outWidth > 0 && bounds.outHeight > 0)
            return file
        } catch (_: Exception) {
            file.delete()
            throw JuguitoException(R.string.error_copy_cover)
        }
    }

    override suspend fun remove(id: Long) = withContext(Dispatchers.IO) {
        val cover = context.tbrCoverFile(dao.coverName(id))
        withContext(NonCancellable) {
            check(dao.delete(id) == 1)
            cover?.delete()
            Unit
        }
    }
}
