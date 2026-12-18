package com.juguito.juguitoreader.ui.common.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

// The Material calendar has a minimum width of 360 dp. Keep all seven days visible below it.
@Composable
internal fun NarrowCalendar(state: DatePickerState) {
    val locale = Locale.getDefault()
    val month = YearMonth.from(Instant.ofEpochMilli(state.displayedMonthMillis).atZone(ZoneOffset.UTC))
    val first = WeekFields.of(locale).firstDayOfWeek
    val offset = (month.atDay(1).dayOfWeek.value - first.value + 7) % 7
    val colors = MaterialTheme.colorScheme
    fun selectMonth(value: YearMonth) {
        state.displayedMonthMillis = value.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    Column(Modifier.padding(vertical = 8.dp)) {
        Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            val selected = state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC) }
            Text(
                selected?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)) ?: "—",
                Modifier.weight(1f)
            )
            IconButton(onClick = { state.displayMode = DisplayMode.Input }) {
                Icon(Icons.Default.Edit, stringResource(R.string.edit))
            }
        }
        CalendarStep(month.year.toString(), month.year > state.yearRange.first, month.year < state.yearRange.last) {
            selectMonth(month.plusYears(it))
        }
        CalendarStep(
            month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale),
            month.minusMonths(1).year in state.yearRange,
            month.plusMonths(1).year in state.yearRange
        ) { selectMonth(month.plusMonths(it)) }
        Row {
            repeat(7) {
                Text(
                    first.plus(it.toLong()).getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
        repeat((offset + month.lengthOfMonth() + 6) / 7) { week ->
            Row {
                repeat(7) { column ->
                    val day = week * 7 + column - offset + 1
                    if (day in 1..month.lengthOfMonth()) {
                        val millis = month.atDay(day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                        val selected = state.selectedDateMillis == millis
                        Text(
                            day.toString(),
                            Modifier.weight(1f).heightIn(min = 48.dp)
                                .background(if (selected) colors.primaryContainer else colors.surface, CircleShape)
                                .selectable(selected) { state.selectedDateMillis = millis }
                                .padding(vertical = 6.dp),
                            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    } else Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CalendarStep(label: String, previous: Boolean, next: Boolean, move: (Long) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { move(-1) }, enabled = previous) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.previous))
        }
        Text(label, Modifier.weight(1f), textAlign = TextAlign.Center)
        IconButton(onClick = { move(1) }, enabled = next) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next))
        }
    }
}
