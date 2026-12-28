package hu.mostoha.mobile.kmp.huki.service

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Android soon freezes a backgrounded app, failing its requests: work stops once no screen of the app is visible.
 */
class AndroidAppForegroundMonitor : AppForegroundMonitor {

    override val canRunWork: Flow<Boolean> =
        ProcessLifecycleOwner.get().lifecycle.currentStateFlow
            .map { it.isAtLeast(Lifecycle.State.STARTED) }
            .distinctUntilChanged()

    override fun setWorkRunning(isRunning: Boolean) = Unit
}
