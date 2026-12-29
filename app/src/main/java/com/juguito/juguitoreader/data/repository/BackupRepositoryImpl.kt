package com.juguito.juguitoreader.data.repository

import android.content.Context
import com.juguito.juguitoreader.data.local.JuguitoReaderDatabase
import com.juguito.juguitoreader.data.local.dao.BookDAO
import com.juguito.juguitoreader.domain.repository.BackupRepository
import com.juguito.juguitoreader.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class BackupRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
    bookDAO: BookDAO,
    settingsRepository: SettingsRepository,
    database: JuguitoReaderDatabase
) : BackupRepository {
    private val exporter = BackupExportHandler(context, bookDAO, settingsRepository, database)
    private val importer = BackupImportHandler(context, settingsRepository, database)

    override suspend fun exportTo(destinationUri: String) = exporter.exportTo(destinationUri)

    override suspend fun importFrom(sourceUri: String) = importer.importFrom(sourceUri)
}
