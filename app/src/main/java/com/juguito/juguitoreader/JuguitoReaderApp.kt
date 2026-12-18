package com.juguito.juguitoreader

import android.app.Application
import com.juguito.juguitoreader.debug.AppInitializerEntryPoint
import com.juguito.juguitoreader.reminder.StreakReminders
import javax.inject.Inject
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class JuguitoReaderApp : Application() {
    @Inject internal lateinit var reminders: StreakReminders
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch { reminders.observe() }
        val initializers = EntryPointAccessors.fromApplication(
            this,
            AppInitializerEntryPoint::class.java,
        ).initializers()
        initializers.forEach { initializer ->
            appScope.launch { initializer.onAppStart() }
        }
    }
}
