package com.juguito.juguitoreader.ui.physicalsession

import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.domain.repository.SettingsRepository
import com.juguito.juguitoreader.domain.usecase.book.GetBookByIdUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.SavePhysicalReadingSessionUseCase
import com.juguito.juguitoreader.ui.common.UiText
import com.juguito.juguitoreader.ui.common.asUiText
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

internal enum class SessionDialog { EXIT, FINISH }

internal data class PhysicalReadingSessionUiState(
    val book: Book? = null,
    val loading: Boolean = true,
    val clock: PhysicalReadingClock = PhysicalReadingClock(),
    val dialog: SessionDialog? = null,
    val saving: Boolean = false,
    val darkTheme: Boolean? = null,
    val saveError: UiText? = null
)

internal sealed interface PhysicalReadingSessionEvent {
    data class VisibilityChanged(val visible: Boolean) : PhysicalReadingSessionEvent
    data class ChangeTheme(val dark: Boolean) : PhysicalReadingSessionEvent
    data class SaveProgress(val unit: ProgressUnit, val current: Int, val total: Int) :
        PhysicalReadingSessionEvent
    data object TogglePause : PhysicalReadingSessionEvent
    data object Finish : PhysicalReadingSessionEvent
    data object Back : PhysicalReadingSessionEvent
    data object DismissDialog : PhysicalReadingSessionEvent
    data object Discard : PhysicalReadingSessionEvent
    data object SaveTime : PhysicalReadingSessionEvent
}

@HiltViewModel
internal class PhysicalReadingSessionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getBookById: GetBookByIdUseCase,
    private val saveSession: SavePhysicalReadingSessionUseCase,
    private val settings: SettingsRepository
) : ViewModel() {
    private val bookId = checkNotNull(savedStateHandle.get<Int>("bookId"))
    private val _uiState = MutableStateFlow(PhysicalReadingSessionUiState())
    val uiState = _uiState.asStateFlow()
    private val _effects = Channel<UiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var visible = false
    private var wantsToRun = true
    private var finishedDate: LocalDate? = null

    init {
        viewModelScope.launch {
            val book = try {
                getBookById(bookId)?.takeIf { it.isPhysical }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            _uiState.update { it.copy(book = book, loading = false) }
            updateClock()
        }
        viewModelScope.launch {
            settings.physicalSessionDarkThemeFlow.catch { if (it !is java.io.IOException) throw it }
                .collect { dark -> _uiState.update { it.copy(darkTheme = dark) } }
        }
    }

    fun onEvent(event: PhysicalReadingSessionEvent) {
        when (event) {
            is PhysicalReadingSessionEvent.VisibilityChanged -> {
                visible = event.visible
                updateClock()
            }
            is PhysicalReadingSessionEvent.ChangeTheme -> changeTheme(event.dark)
            PhysicalReadingSessionEvent.TogglePause -> {
                wantsToRun = !wantsToRun
                updateClock()
            }
            PhysicalReadingSessionEvent.Finish -> {
                finishedDate = LocalDate.now()
                setDialog(SessionDialog.FINISH)
            }
            PhysicalReadingSessionEvent.Back -> {
                if (_uiState.value.book == null) navigateBack() else setDialog(SessionDialog.EXIT)
            }
            PhysicalReadingSessionEvent.DismissDialog -> setDialog(null)
            PhysicalReadingSessionEvent.Discard -> navigateBack()
            PhysicalReadingSessionEvent.SaveTime -> save(null)
            is PhysicalReadingSessionEvent.SaveProgress -> save(
                ReadingProgress(bookId, event.unit, event.total, event.current, 0f, System.currentTimeMillis())
            )
        }
    }

    private fun updateClock() {
        val now = SystemClock.elapsedRealtime()
        _uiState.update {
            val running = visible && wantsToRun && it.book != null && it.dialog == null
            it.copy(clock = it.clock.withRunning(running, now))
        }
    }

    private fun setDialog(dialog: SessionDialog?) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(dialog = dialog, saveError = null) }
        updateClock()
    }

    private fun save(progress: ReadingProgress?) {
        val state = _uiState.value
        val date = finishedDate ?: return
        if (state.saving || state.dialog != SessionDialog.FINISH) return
        _uiState.update { it.copy(saving = true, saveError = null) }

        viewModelScope.launch {
            saveSession(bookId, date, state.clock.accumulatedMillis, progress)
                .onSuccess { navigateBack() }
                .onFailure { error ->
                    _uiState.update { it.copy(saving = false, saveError = error.asUiText()) }
                }
        }
    }

    private fun changeTheme(dark: Boolean) {
        viewModelScope.launch {
            try {
                settings.savePhysicalSessionDarkTheme(dark)
            } catch (_: java.io.IOException) {
                _effects.send(UiEffect.ShowSnackbar(UiText.StringResource(R.string.session_theme_error)))
            }
        }
    }

    private fun navigateBack() {
        _effects.trySend(UiEffect.NavigateBack)
    }
}
