package hu.mostoha.mobile.kmp.huki.service

import kotlinx.coroutines.flow.MutableStateFlow

class FakeNetworkMonitor(isOnline: Boolean = true) : NetworkMonitor {
    override val isOnline = MutableStateFlow(isOnline)
}
