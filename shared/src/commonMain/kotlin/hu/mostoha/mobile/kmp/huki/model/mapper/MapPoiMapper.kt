package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.MapPoi
import hu.mostoha.mobile.kmp.huki.model.domain.Place
import hu.mostoha.mobile.kmp.huki.model.domain.PlaceCategory
import hu.mostoha.mobile.kmp.huki.model.domain.PlaceSource
import kotlin.math.roundToLong

private const val MAP_POI_ID_PREFIX = "map_poi"
private const val MAP_POI_ID_PRECISION = 1_000.0

/**
 * Mapbox tiles carry no OSM id, so the place history key is built from the name and the ~100 m rounded position:
 * a label's point is only as precise as its tile, so it moves a few metres between zoom levels.
 */
fun MapPoi.toPlace(): Place =
    Place(
        osmId = "$MAP_POI_ID_PREFIX:${location.latitude.toIdPart()}:${location.longitude.toIdPart()}:$name",
        location = location,
        name = name,
        placeSource = PlaceSource.MAP_POI,
        placeCategory = toPlaceCategory(),
        elevation = elevation,
    )

fun MapPoi.toPlaceCategory(): PlaceCategory? {
    val icon = maki ?: return poiClass?.let { CLASS_CATEGORIES[it] }
    return MAKI_CATEGORIES[icon]
        ?: MAKI_PREFIX_CATEGORIES.entries.firstOrNull { icon.startsWith(it.key) }?.value
        ?: poiClass?.let { CLASS_CATEGORIES[it] }
}

private fun Double.toIdPart(): Long = (this * MAP_POI_ID_PRECISION).roundToLong()

private val MAKI_CATEGORIES = mapOf(
    "alcohol-shop" to PlaceCategory.SHOP,
    "aquarium" to PlaceCategory.WILDLIFE_PARK,
    "bakery" to PlaceCategory.SHOP,
    "bar" to PlaceCategory.RESTAURANT,
    "beer" to PlaceCategory.RESTAURANT,
    "bus" to PlaceCategory.PUBLIC_TRANSPORT,
    "cafe" to PlaceCategory.RESTAURANT,
    "campsite" to PlaceCategory.CAMP_SITE,
    "castle" to PlaceCategory.CASTLE,
    "confectionery" to PlaceCategory.RESTAURANT,
    "drinking-water" to PlaceCategory.DRINKING_WATER,
    "fast-food" to PlaceCategory.RESTAURANT,
    "ferry" to PlaceCategory.PUBLIC_TRANSPORT,
    "garden" to PlaceCategory.GARDEN,
    "grocery" to PlaceCategory.SHOP,
    "ice-cream" to PlaceCategory.RESTAURANT,
    "information" to PlaceCategory.GUIDEPOST,
    "monument" to PlaceCategory.HISTORIC,
    "mountain" to PlaceCategory.PEAK,
    "museum" to PlaceCategory.MUSEUM,
    "observation-tower" to PlaceCategory.VIEWPOINT,
    "parking" to PlaceCategory.PARKING,
    "parking-garage" to PlaceCategory.PARKING,
    "pharmacy" to PlaceCategory.PHARMACY,
    "picnic-site" to PlaceCategory.CAMP_SITE,
    "place-of-worship" to PlaceCategory.CHURCH,
    "shelter" to PlaceCategory.CAMP_SITE,
    "shop" to PlaceCategory.SHOP,
    "toilet" to PlaceCategory.TOILET,
    "viewpoint" to PlaceCategory.VIEWPOINT,
    "volcano" to PlaceCategory.PEAK,
    "waterfall" to PlaceCategory.WATERFALL,
    "zoo" to PlaceCategory.WILDLIFE_PARK,
)

private val MAKI_PREFIX_CATEGORIES = mapOf(
    "rail" to PlaceCategory.PUBLIC_TRANSPORT,
    "religious-" to PlaceCategory.CHURCH,
    "restaurant" to PlaceCategory.RESTAURANT,
)

private val CLASS_CATEGORIES = mapOf(
    "food_and_drink" to PlaceCategory.RESTAURANT,
    "food_and_drink_stores" to PlaceCategory.SHOP,
    "historic" to PlaceCategory.HISTORIC,
    "religion" to PlaceCategory.CHURCH,
    "transit" to PlaceCategory.PUBLIC_TRANSPORT,
)
