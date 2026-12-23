package hu.mostoha.mobile.kmp.huki.model.data

import kotlinx.serialization.Serializable

/**
 * One route of the HuKi-Tiles `routes` trail property, a JSON list kept as a string since tile properties are flat.
 */
@Serializable
data class TrailRouteEntry(
    val id: Long,
    val jel: String? = null,
    val name: String? = null,
    val ref: String? = null,
    val route: String? = null,
    val km: Double? = null,
    val partial: Boolean = false,
)
