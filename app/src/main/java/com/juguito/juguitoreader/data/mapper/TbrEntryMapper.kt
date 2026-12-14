package com.juguito.juguitoreader.data.mapper

import com.juguito.juguitoreader.data.local.entity.TbrEntryEntity
import com.juguito.juguitoreader.domain.model.TbrEntry

fun TbrEntryEntity.toDomain(coverUrl: String?) = TbrEntry(id, title, author, series, genre, coverUrl)

fun TbrEntry.toEntity(coverName: String?) = TbrEntryEntity(id, title, author, series, genre, coverName)
