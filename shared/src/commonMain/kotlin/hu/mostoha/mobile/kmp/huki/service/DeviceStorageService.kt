package hu.mostoha.mobile.kmp.huki.service

interface DeviceStorageService {
    /**
     * The space left for the app's own files, null when the platform can't tell.
     */
    fun availableBytes(): Long?
}
