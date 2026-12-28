package hu.mostoha.mobile.kmp.huki.service

import kotlinx.coroutines.flow.MutableStateFlow

class FakeAppForegroundMonitor : AppForegroundMonitor {
    override val canRunWork = MutableStateFlow(true)
    var hasRunningWork = false

    override fun setWorkRunning(isRunning: Boolean) {
        hasRunningWork = isRunning
    }
}
