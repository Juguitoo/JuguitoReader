package com.juguito.juguitoreader.ui.tbr

import com.juguito.juguitoreader.domain.model.TbrEntry
import com.juguito.juguitoreader.ui.common.UiText
import java.text.Normalizer

data class TbrUiState(
    val loading: Boolean = true,
    val loadError: UiText? = null,
    val entries: List<TbrEntry> = emptyList(),
    val query: String = "",
    val drawFilters: TbrFilters? = null,
    val draw: TbrDraw? = null,
    val draft: TbrEntry? = null,
    val pendingRemoval: TbrEntry? = null,
    val busy: Boolean = false,
    val saveError: UiText? = null
) {
    val matches by lazy {
        val key = query.searchKey()
        if (key.isEmpty()) entries else entries.filter {
            key in it.title.searchKey() || key in it.author.searchKey() ||
                key in it.genre.searchKey() || key in it.series.searchKey()
        }
    }
    val candidates by lazy { drawFilters?.applyTo(entries).orEmpty() }
}

private val marks = Regex("\\p{M}+")
private fun String.searchKey() = Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(marks, "")

data class TbrFilters(val genre: String = "", val series: String = "") {
    val active get() = genre.isNotBlank() || series.isNotBlank()

    fun applyTo(entries: List<TbrEntry>): List<TbrEntry> {
        if (!active) return entries
        val genreKey = genre.searchKey()
        val seriesKey = series.searchKey()
        return entries.filter { entry ->
            genreKey in entry.genre.searchKey() && seriesKey in entry.series.searchKey()
        }
    }
}

data class TbrDraw(val winner: TbrEntry, val round: Int)

sealed interface TbrEvent {
    data object OpenDraw : TbrEvent
    data object Draw : TbrEvent
    data class Filter(val filters: TbrFilters) : TbrEvent
    data class Search(val query: String) : TbrEvent
    data class Edit(val entry: TbrEntry) : TbrEvent
    data class Remove(val entry: TbrEntry) : TbrEvent
    data object ConfirmRemoval : TbrEvent
    data object Save : TbrEvent
    data object Dismiss : TbrEvent
    data object Retry : TbrEvent
}
