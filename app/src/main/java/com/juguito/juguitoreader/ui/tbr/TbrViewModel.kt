package com.juguito.juguitoreader.ui.tbr

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.usecase.tbr.ObserveTbrUseCase
import com.juguito.juguitoreader.domain.usecase.tbr.PickTbrEntryUseCase
import com.juguito.juguitoreader.domain.usecase.tbr.RemoveTbrEntryUseCase
import com.juguito.juguitoreader.domain.usecase.tbr.SaveTbrEntryUseCase
import com.juguito.juguitoreader.ui.common.UiText
import com.juguito.juguitoreader.ui.common.asUiText
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TbrViewModel @Inject constructor(
    private val observe: ObserveTbrUseCase,
    private val save: SaveTbrEntryUseCase,
    private val remove: RemoveTbrEntryUseCase,
    private val pick: PickTbrEntryUseCase
) : ViewModel() {
    private val state = MutableStateFlow(TbrUiState())
    val uiState = state.asStateFlow()
    private val effects = Channel<UiEffect>(Channel.BUFFERED)
    val effect = effects.receiveAsFlow()

    init { load() }

    private fun load() {
        state.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            observe().collect { result ->
                result.onSuccess { entries ->
                    state.update {
                        it.copy(loading = false, entries = entries, draw = it.draw?.takeIf { draw -> draw.winner in entries },
                            drawFilters = it.drawFilters?.takeIf { entries.isNotEmpty() },
                            query = if (entries.isEmpty()) "" else it.query)
                    }
                }.onFailure { error ->
                    state.update { it.copy(loading = false, loadError = error.asUiText()) }
                }
            }
        }
    }

    fun onEvent(event: TbrEvent) {
        val current = state.value
        if (current.busy) return
        when (event) {
            is TbrEvent.Search -> state.update { it.copy(query = event.query) }
            TbrEvent.OpenDraw -> if (current.entries.isNotEmpty()) {
                state.update { it.copy(drawFilters = it.drawFilters ?: TbrFilters(), draw = null) }
            }
            is TbrEvent.Filter -> state.update { it.copy(drawFilters = event.filters) }
            is TbrEvent.Edit -> state.update { it.copy(draft = event.entry, saveError = null) }
            is TbrEvent.Remove -> state.update { it.copy(pendingRemoval = event.entry) }
            TbrEvent.Draw -> if (current.candidates.isNotEmpty()) pick(current.candidates).getOrNull()?.let { winner ->
                state.update { it.copy(draw = TbrDraw(winner, (it.draw?.round ?: 0) + 1)) }
            }
            TbrEvent.Dismiss -> state.update { it.copy(draft = null, pendingRemoval = null, saveError = null, draw = null, drawFilters = null) }
            TbrEvent.Retry -> if (current.loadError != null) load()
            TbrEvent.Save -> current.draft?.let { entry ->
                state.update { it.copy(busy = true) }
                viewModelScope.launch {
                    save(entry).onSuccess {
                        state.update { it.copy(busy = false, draft = null, saveError = null, query = "") }
                        effects.send(UiEffect.ShowSnackbar(UiText.StringResource(R.string.tbr_saved)))
                    }.onFailure { error ->
                        state.update { it.copy(busy = false, saveError = error.asUiText()) }
                    }
                }
            }
            TbrEvent.ConfirmRemoval -> current.pendingRemoval?.let { entry ->
                state.update { it.copy(busy = true) }
                viewModelScope.launch {
                    val result = remove(entry.id)
                    state.update { it.copy(busy = false, pendingRemoval = null) }
                    val message = result.exceptionOrNull()?.asUiText() ?: UiText.StringResource(R.string.tbr_removed)
                    effects.send(UiEffect.ShowSnackbar(message))
                }
            }
        }
    }
}
