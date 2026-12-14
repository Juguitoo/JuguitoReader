package com.juguito.juguitoreader.ui.physicalsession

import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.ui.common.UiText

internal data class PhysicalReadingSessionUiState(
    val book: Book? = null,
    val loading: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val clock: PhysicalReadingClock = PhysicalReadingClock(),
    val dialog: SessionDialog? = null,
    val saving: Boolean = false,
    val saveError: UiText? = null
)
