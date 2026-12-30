package hu.mostoha.mobile.kmp.huki.features.offlinedownload

import hu.mostoha.mobile.kmp.huki.features.main.UiEffect
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadSource

sealed interface OfflineDownloadUiEffects : UiEffect {
    data object Dismiss : OfflineDownloadUiEffects

    /**
     * Sent as Download is tapped, before a hand-drawn area gets its name: [source] is the area to download.
     */
    data class Started(val source: OfflineDownloadSource) : OfflineDownloadUiEffects
}
