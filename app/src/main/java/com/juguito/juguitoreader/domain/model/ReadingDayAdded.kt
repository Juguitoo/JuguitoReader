package com.juguito.juguitoreader.domain.model

import java.time.LocalDate

data class ReadingDayAdded(val date: String, val dates: List<String>, val today: LocalDate)
