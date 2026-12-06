package com.juguito.juguitoreader.ui.readingactivity.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.DailyReading
import com.juguito.juguitoreader.ui.common.components.JuguitoDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingSessionsSheet(
    sessions: List<DailyReading>,
    showDigitalMetrics: Boolean,
    onDismiss: () -> Unit,
    onDelete: (String) -> Unit,
    onAdd: (date: String, durationMillis: Long) -> Unit,
    onEdit: (DailyReading, totalMillis: Long) -> Unit
) {
    val orderedSessions = remember(sessions) { sessions.sortedByDescending { it.date } }
    var isEditing by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteDate by remember { mutableStateOf<String?>(null) }
    var showAddForm by rememberSaveable { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<DailyReading?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.your_reading_sessions),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (orderedSessions.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            isEditing = !isEditing
                            if (!isEditing) pendingDeleteDate = null
                        }
                    ) {
                        Text(stringResource(if (isEditing) R.string.done else R.string.edit))
                    }
                }
            }

            Text(
                text = stringResource(R.string.daily_progress_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (orderedSessions.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_sessions_saved),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(orderedSessions, key = { it.date }) { session ->
                        ReadingSessionRow(
                            session = session,
                            isEditing = isEditing,
                            showDigitalMetrics = showDigitalMetrics,
                            onEdit = { editingSession = session },
                            onDelete = { pendingDeleteDate = session.date }
                        )
                    }
                }
            }

            Button(
                onClick = { showAddForm = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.add_session))
            }
        }
    }

    if (showAddForm) {
        ReadingSessionFormDialog(
            session = null,
            onDismiss = { showAddForm = false },
            onSave = { date, millis -> onAdd(date, millis) }
        )
    }

    editingSession?.let { session ->
        ReadingSessionFormDialog(
            session = session,
            onDismiss = { editingSession = null },
            onSave = { _, millis -> onEdit(session, millis) }
        )
    }

    pendingDeleteDate?.let { date ->
        JuguitoDialog(
            onDismissRequest = { pendingDeleteDate = null },
            title = stringResource(R.string.delete_daily_reading_title),
            message = stringResource(R.string.delete_daily_reading_confirmation, date),
            confirmButtonText = stringResource(R.string.delete),
            dismissButtonText = stringResource(R.string.cancel),
            isDestructive = true,
            onConfirm = {
                onDelete(date)
                pendingDeleteDate = null
            }
        )
    }
}

