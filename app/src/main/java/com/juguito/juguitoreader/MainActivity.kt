package com.juguito.juguitoreader

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.juguito.juguitoreader.reminder.StreakReminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.juguito.juguitoreader.ui.navigation.JuguitoApp
import com.juguito.juguitoreader.ui.physicalsession.ReadingTimerNotifications
import com.juguito.juguitoreader.ui.theme.JuguitoReaderTheme
import com.juguito.juguitoreader.ui.theme.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject internal lateinit var reminders: StreakReminders
    @Inject internal lateinit var readingTimer: ReadingTimerNotifications
    private val viewModel: ThemeViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        // The user can change notification access outside the app.
        lifecycleScope.launch(Dispatchers.IO) { reminders.refresh() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val resumeBookId = if (savedInstanceState == null) readingTimer.pendingBookId() else null
        setContent {
            val currentTheme by viewModel.appTheme.collectAsStateWithLifecycle()

            JuguitoReaderTheme(appTheme = currentTheme) {
                JuguitoApp(resumeBookId = resumeBookId)
            }
        }
    }
}
