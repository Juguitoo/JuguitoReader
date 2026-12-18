package com.juguito.juguitoreader.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juguito.juguitoreader.domain.usecase.stats.ObserveStreakGrowthUseCase
import com.juguito.juguitoreader.domain.usecase.stats.StreakGrowth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StreakViewModel @Inject constructor(observeGrowth: ObserveStreakGrowthUseCase) : ViewModel() {
    private val pending = MutableStateFlow<StreakGrowth?>(null)
    val uiState = pending.asStateFlow()

    init {
        viewModelScope.launch {
            observeGrowth().collect { pending.value = it }
        }
    }

    fun dismiss(growth: StreakGrowth) {
        pending.compareAndSet(growth, null)
    }
}
