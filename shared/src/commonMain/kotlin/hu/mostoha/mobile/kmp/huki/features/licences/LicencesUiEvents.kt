package hu.mostoha.mobile.kmp.huki.features.licences

import hu.mostoha.mobile.kmp.huki.model.domain.Licence

sealed interface LicencesUiEvents {
    data object ScreenViewed : LicencesUiEvents
    data class LicenceClicked(val licence: Licence) : LicencesUiEvents
}
