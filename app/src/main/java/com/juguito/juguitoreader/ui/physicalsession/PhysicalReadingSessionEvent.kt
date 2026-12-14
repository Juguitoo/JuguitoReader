package com.juguito.juguitoreader.ui.physicalsession

import com.juguito.juguitoreader.domain.enums.ProgressUnit

sealed interface PhysicalReadingSessionEvent {
    data object Foreground : PhysicalReadingSessionEvent
    data object Background : PhysicalReadingSessionEvent
    data class SaveProgress(val unit: ProgressUnit, val current: Int, val total: Int) : PhysicalReadingSessionEvent
    data object TogglePause : PhysicalReadingSessionEvent
    data object Finish : PhysicalReadingSessionEvent
    data object Back : PhysicalReadingSessionEvent
    data object DismissDialog : PhysicalReadingSessionEvent
    data object Discard : PhysicalReadingSessionEvent
    data object SaveTime : PhysicalReadingSessionEvent
}
