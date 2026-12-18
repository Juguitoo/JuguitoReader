package com.juguito.juguitoreader.ui.physicalsession

import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.domain.usecase.book.GetBookByIdUseCase
import com.juguito.juguitoreader.domain.usecase.dailyReading.AddPhysicalReadingSessionUseCase
import com.juguito.juguitoreader.ui.common.asUiText
import com.juguito.juguitoreader.ui.common.interfaces.UiEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

internal enum class SessionDialog { EXIT, FINISH }

@HiltViewModel
internal class PhysicalReadingSessionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getBookById: GetBookByIdUseCase,
    private val notifications: ReadingTimerNotifications,
    private val addPhysicalReadingSessionUseCase: AddPhysicalReadingSessionUseCase
) : ViewModel() {
    private val bookId = checkNotNull(savedStateHandle.get<Int>("bookId"))
    private val _uiState = MutableStateFlow(PhysicalReadingSessionUiState())
    val uiState = _uiState.asStateFlow()
    private val _effects = Channel<UiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val restoredClock = notifications.restore(bookId)
    internal var elapsedRealtime: () -> Long = SystemClock::elapsedRealtime
    private var wantsToRun = restoredClock?.isRunning ?: true
    private var inBackground = false
    private var closed = false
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
            _uiState.update {
                it.copy(book = book, loading = false, clock = restoredClock ?: PhysicalReadingClock())
            }
            updateClock()
            if (inBackground) showBackgroundTimer()
        }
    }

    fun onEvent(event: PhysicalReadingSessionEvent) {
        if (closed) return
        when (event) {
            PhysicalReadingSessionEvent.Foreground -> {
                inBackground = false
                notifications.clear()
                _uiState.update { it.copy(notificationsEnabled = notifications.canNotify()) }
            }
            PhysicalReadingSessionEvent.Background -> {
                inBackground = true
                showBackgroundTimer()
            }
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
            PhysicalReadingSessionEvent.Discard -> {
                if (!_uiState.value.saving) navigateBack()
            }
            PhysicalReadingSessionEvent.SaveTime -> save(null)
            is PhysicalReadingSessionEvent.SaveProgress -> save(
                ReadingProgress(bookId, event.unit, event.total, event.current, 0f, System.currentTimeMillis())
            )
        }
    }

    private fun showBackgroundTimer() {
        val state = _uiState.value
        val book = state.book ?: return
        if (!closed && !state.saving) notifications.background(bookId, book.title, state.clock)
    }

    private fun updateClock() {
        val now = elapsedRealtime()
        _uiState.update {
            val running = wantsToRun && it.book != null && it.dialog == null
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
            addPhysicalReadingSessionUseCase(bookId, date, state.clock.accumulatedMillis, progress)
                .onSuccess { navigateBack() }
                .onFailure { error ->
                    _uiState.update { it.copy(saving = false, saveError = error.asUiText()) }
                }
        }
    }

    private fun navigateBack() {
        closed = true
        notifications.clear()
        _effects.trySend(UiEffect.NavigateBack)
    }
}
