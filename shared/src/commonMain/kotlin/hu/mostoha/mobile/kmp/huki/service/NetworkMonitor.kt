package hu.mostoha.mobile.kmp.huki.service

import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {
    /**
     * Whether the device has a network with internet access, starting with the current state.
     */
    val isOnline: Flow<Boolean>
}
