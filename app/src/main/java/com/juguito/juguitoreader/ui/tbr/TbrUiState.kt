package com.juguito.juguitoreader.ui.tbr

import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.ui.common.UiText

data class TbrUiState(
    val loading: Boolean = true,
    val loadError: UiText? = null,
    val entries: List<TbrEntry> = emptyList(),
    val query: String = "",
    val draft: TbrEntry? = null,
    val pendingRemoval: TbrEntry? = null,
    val busy: Boolean = false,
    val saveError: UiText? = null
)

sealed interface TbrEvent {
    data class Search(val query: String) : TbrEvent
    data class Edit(val entry: TbrEntry) : TbrEvent
    data class Remove(val entry: TbrEntry) : TbrEvent
    data object ConfirmRemoval : TbrEvent
    data object Save : TbrEvent
    data object Dismiss : TbrEvent
    data object Retry : TbrEvent
}
