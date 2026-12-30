package hu.mostoha.mobile.kmp.huki.features.offlineareas

sealed interface OfflineAreasUiEvents {
    data object ScreenViewed : OfflineAreasUiEvents
    data object BackClicked : OfflineAreasUiEvents
    data object AddClicked : OfflineAreasUiEvents
    data object GuideClicked : OfflineAreasUiEvents
    data class OpenClicked(val area: OfflineAreaItem) : OfflineAreasUiEvents
    data class DeleteClicked(val area: OfflineAreaItem) : OfflineAreasUiEvents
    data object DeleteConfirmed : OfflineAreasUiEvents
    data object DeleteDismissed : OfflineAreasUiEvents
    data class RefreshClicked(val area: OfflineAreaItem) : OfflineAreasUiEvents
    data object RefreshConfirmed : OfflineAreasUiEvents
    data object RefreshDismissed : OfflineAreasUiEvents
    data class RenameClicked(val area: OfflineAreaItem) : OfflineAreasUiEvents
    data class RenameConfirmed(val name: String) : OfflineAreasUiEvents
    data object RenameDismissed : OfflineAreasUiEvents
    data object DeleteAllClicked : OfflineAreasUiEvents
    data object DeleteAllConfirmed : OfflineAreasUiEvents
    data object DeleteAllDismissed : OfflineAreasUiEvents
}
