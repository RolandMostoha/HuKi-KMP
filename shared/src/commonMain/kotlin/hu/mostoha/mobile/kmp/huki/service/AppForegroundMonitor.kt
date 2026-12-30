package hu.mostoha.mobile.kmp.huki.service

import kotlinx.coroutines.flow.Flow

interface AppForegroundMonitor {
    /**
     * Whether the app may run its work, starting with the current state: true in the foreground, false once it left
     * it and the platform gives no more background time.
     */
    val canRunWork: Flow<Boolean>

    /**
     * Asks for background time while work runs, where the platform gives some, and gives it back once the work stopped.
     */
    fun setWorkRunning(isRunning: Boolean)
}
