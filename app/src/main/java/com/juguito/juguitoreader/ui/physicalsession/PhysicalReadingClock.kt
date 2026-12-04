package com.juguito.juguitoreader.ui.physicalsession

internal data class PhysicalReadingClock(
    val accumulatedMillis: Long = 0,
    val startedAtMillis: Long? = null
) {
    val isRunning: Boolean get() = startedAtMillis != null

    fun elapsedAt(nowMillis: Long): Long =
        accumulatedMillis + (startedAtMillis?.let { (nowMillis - it).coerceAtLeast(0) } ?: 0)

    fun withRunning(running: Boolean, nowMillis: Long): PhysicalReadingClock = when {
        running == isRunning -> this
        running -> copy(startedAtMillis = nowMillis)
        else -> PhysicalReadingClock(elapsedAt(nowMillis))
    }
}
