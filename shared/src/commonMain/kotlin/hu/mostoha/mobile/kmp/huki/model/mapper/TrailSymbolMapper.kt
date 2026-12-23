package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.domain.JelSymbol
import hu.mostoha.mobile.kmp.huki.model.domain.TrailSymbol

private val stripeColors = mapOf(
    'k' to TrailSymbol.BLUE_STRIPE,
    'p' to TrailSymbol.RED_STRIPE,
    's' to TrailSymbol.YELLOW_STRIPE,
    'z' to TrailSymbol.GREEN_STRIPE,
)

/**
 * Shapes painted in any of the four stripe colours, keyed by the jel value after its colour letter.
 */
private val colouredShapes = mapOf(
    "+" to TrailSymbol.CROSS,
    "3" to TrailSymbol.TRIANGLE,
    "4" to TrailSymbol.SQUARE,
    "q" to TrailSymbol.CIRCLE,
    "b" to TrailSymbol.CAVE,
    "l" to TrailSymbol.RUIN,
    "c" to TrailSymbol.ROUND_TOUR,
    "t" to TrailSymbol.EDUCATIONAL_TRAIL,
    "eml" to TrailSymbol.MONUMENT,
    "tmp" to TrailSymbol.CHAPEL,
    "pec" to TrailSymbol.STAMP,
    "x" to TrailSymbol.SKI,
    "m" to TrailSymbol.MARY_WAY,
    "mtb" to TrailSymbol.BICYCLE,
    "fut" to TrailSymbol.RUNNING,
    "lo" to TrailSymbol.HORSE,
    "ivv" to TrailSymbol.IVV,
    "sziv" to TrailSymbol.HEART,
    "nw" to TrailSymbol.NORDIC_WALKING,
    "alp" to TrailSymbol.ALPANNONIA,
)

private val namedRoutes = mapOf(
    JelSymbol.LM to TrailSymbol.MARY_WAY,
    JelSymbol.SMZ to TrailSymbol.HUNGARIAN_PILGRIM,
    JelSymbol.STJ to TrailSymbol.ST_JAMES,
    JelSymbol.STE to TrailSymbol.ST_ELIZABETH,
    JelSymbol.SGY to TrailSymbol.PEARLS,
    JelSymbol.REFUT to TrailSymbol.REFORMATION,
    JelSymbol.FPUT to TrailSymbol.PAULINE,
    JelSymbol.BUT to TrailSymbol.MINERS,
    JelSymbol.ZUT to TrailSymbol.GREENWAY,
    JelSymbol.SHOR to TrailSymbol.HORIZONT,
    JelSymbol.ZBIC to TrailSymbol.BICYCLE,
    JelSymbol.FLO to TrailSymbol.HORSE,
    JelSymbol.NW to TrailSymbol.NORDIC_WALKING,
    JelSymbol.TNY to TrailSymbol.TURKS,
    JelSymbol.MBERC to TrailSymbol.MATRA_RIDGES,
    JelSymbol.STM to TrailSymbol.ST_MARTIN,
    JelSymbol.PSTM to TrailSymbol.ST_MARTIN,
    JelSymbol.PEK to TrailSymbol.PECS_FOREST,
    JelSymbol.ZSZOLO to TrailSymbol.ZEMPLEN_FRUIT,
    JelSymbol.PBOR to TrailSymbol.WINE,
)

/**
 * The Trail Symbols guide entry explaining this marking, null for markings the guide doesn't cover.
 */
fun JelSymbol.toTrailSymbol(): TrailSymbol? {
    namedRoutes[this]?.let { return it }
    val colour = osmValue.first()
    if (colour !in stripeColors) return null
    val shape = osmValue.drop(1)
    return if (shape.isEmpty()) stripeColors[colour] else colouredShapes[shape]
}
