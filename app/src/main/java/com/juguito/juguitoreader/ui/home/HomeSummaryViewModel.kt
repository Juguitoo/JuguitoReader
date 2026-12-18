package com.juguito.juguitoreader.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juguito.juguitoreader.domain.usecase.stats.ObserveReadingTodayUseCase
import com.juguito.juguitoreader.domain.usecase.stats.ReadingToday
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HomeSummaryViewModel @Inject constructor(
    observeReadingToday: ObserveReadingTodayUseCase
) : ViewModel() {
    // A summary failure must never block access to the user's books.
    val uiState: StateFlow<ReadingToday?> = observeReadingToday()
        .catch { error -> error.printStackTrace() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), null)
}
