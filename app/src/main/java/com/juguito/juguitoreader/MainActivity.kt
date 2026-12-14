package com.juguito.juguitoreader

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.juguito.juguitoreader.ui.navigation.JuguitoApp
import com.juguito.juguitoreader.ui.physicalsession.ReadingTimerNotifications
import com.juguito.juguitoreader.ui.theme.JuguitoReaderTheme
import com.juguito.juguitoreader.ui.theme.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject internal lateinit var readingTimer: ReadingTimerNotifications
    private val viewModel: ThemeViewModel by viewModels()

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
