package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import org.maplibre.spatialk.units.Length
import org.maplibre.spatialk.units.extensions.inMeters
import org.maplibre.spatialk.units.extensions.meters
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

private const val EARTH_RADIUS_METERS = 6_371_008.8
private const val DEGREES_PER_RADIAN = 180.0 / PI
private const val SQUARE_METERS_PER_SQUARE_KILOMETER = 1_000_000.0

/**
 * Grid cells per corridor radius: finer cells only smooth curves no one sees at the zoom the corridor fits the screen.
 */
private const val CELLS_PER_RADIUS = 8

/**
 * Caps the grid of a long trail: its cells grow instead, the outline stays as smooth relative to the screen.
 */
private const val MAX_CELLS_PER_SIDE = 400

/**
 * Track points closer than this fraction of the radius to the simplified line change the outline invisibly.
 */
private const val SIMPLIFY_RADIUS_FRACTION = 0.02

/**
 * The outline of every point within a radius of a path. Rings are closed, [outerRings] counter-clockwise and
 * [holeRings] (left uncovered inside a loop) clockwise in longitude-latitude.
 */
data class CorridorOutline(
    val outerRings: List<List<Location>>,
    val holeRings: List<List<Location>>,
    val areaSquareMeters: Double,
) {
    val areaSquareKilometers: Double
        get() = areaSquareMeters / SQUARE_METERS_PER_SQUARE_KILOMETER

    companion object {
        val Empty = CorridorOutline(emptyList(), emptyList(), 0.0)
    }
}

/**
 * Traces the corridor within [radius] of [path] as the zero line of its distance field: the exact rounded corridor up
 * to a grid cell's linear interpolation error.
 */
fun corridorOutline(path: List<Location>, radius: Length): CorridorOutline {
    if (path.isEmpty() || radius.inMeters <= 0.0) return CorridorOutline.Empty
    val radiusMeters = radius.inMeters
    val projection = LocalProjection(path.sumOf { it.latitude } / path.size)
    val points = path.simplify((radiusMeters * SIMPLIFY_RADIUS_FRACTION).meters).map(projection::toPlane)
    val grid = DistanceGrid.around(points, radiusMeters)
    grid.fill(points)
    val rings = grid.traceRings(radiusMeters)
    val (holes, outers) = rings.partition { ring -> rings.count { it !== ring && it.encloses(ring.first()) } % 2 == 1 }
    val outerRings = outers.map { it.oriented(counterClockwise = true) }
    val holeRings = holes.map { it.oriented(counterClockwise = false) }
    val area = outerRings.sumOf { abs(it.signedArea()) } - holeRings.sumOf { abs(it.signedArea()) }
    return CorridorOutline(
        outerRings = outerRings.map { ring -> ring.map(projection::toLocation) },
        holeRings = holeRings.map { ring -> ring.map(projection::toLocation) },
        areaSquareMeters = area,
    )
}

private data class PlanePoint(
    val x: Double,
    val y: Double,
)

/**
 * Equirectangular metres around [referenceLatitude]: a trail across Hungary stays within a few percent.
 */
private class LocalProjection(referenceLatitude: Double) {
    private val metersPerLongitude = EARTH_RADIUS_METERS * cos(referenceLatitude / DEGREES_PER_RADIAN) /
        DEGREES_PER_RADIAN
    private val metersPerLatitude = EARTH_RADIUS_METERS / DEGREES_PER_RADIAN

    fun toPlane(location: Location) =
        PlanePoint(location.longitude * metersPerLongitude, location.latitude * metersPerLatitude)

    fun toLocation(point: PlanePoint) = Location(point.y / metersPerLatitude, point.x / metersPerLongitude)
}

/**
 * Distances to the path at the corners of square cells. The grid reaches two cells past the corridor, so every ring
 * closes inside it.
 */
private class DistanceGrid(
    private val originX: Double,
    private val originY: Double,
    private val cellSize: Double,
    private val columns: Int,
    private val rows: Int,
    private val reach: Double,
) {
    private val distances = DoubleArray((columns + 1) * (rows + 1)) { Double.MAX_VALUE }

    fun fill(points: List<PlanePoint>) {
        val segments = if (points.size == 1) listOf(points[0] to points[0]) else points.zipWithNext()
        segments.forEach { (from, to) ->
            val firstColumn = column(min(from.x, to.x) - reach)
            val lastColumn = column(max(from.x, to.x) + reach) + 1
            val firstRow = row(min(from.y, to.y) - reach)
            val lastRow = row(max(from.y, to.y) + reach) + 1
            for (j in max(0, firstRow)..min(rows, lastRow)) {
                for (i in max(0, firstColumn)..min(columns, lastColumn)) {
                    val index = j * (columns + 1) + i
                    val distance = segmentDistance(x(i), y(j), from, to)
                    if (distance < distances[index]) distances[index] = distance
                }
            }
        }
    }

    /**
     * Marching squares on distance minus [radius]: each crossed cell edge is one ring vertex, shared by the two cells
     * around it, so linking the cells' segments by their edges closes the rings.
     */
    fun traceRings(radius: Double): List<List<PlanePoint>> {
        val value = { i: Int, j: Int -> distances[j * (columns + 1) + i] - radius }
        val segmentsByEdge = HashMap<Long, MutableList<Int>>()
        val segments = mutableListOf<Pair<Long, Long>>()
        for (j in 0 until rows) {
            for (i in 0 until columns) {
                cellSegments(i, j, value).forEach { segment ->
                    segmentsByEdge.getOrPut(segment.first) { mutableListOf() } += segments.size
                    segmentsByEdge.getOrPut(segment.second) { mutableListOf() } += segments.size
                    segments += segment
                }
            }
        }
        val used = BooleanArray(segments.size)
        return buildList {
            for (start in segments.indices) {
                if (used[start]) continue
                val edges = mutableListOf(segments[start].first)
                var current = start
                var edge = segments[start].second
                used[start] = true
                while (edge != edges.first()) {
                    edges += edge
                    val next = segmentsByEdge.getValue(edge).firstOrNull { !used[it] } ?: break
                    used[next] = true
                    current = next
                    edge = segments[current].let { if (it.first == edge) it.second else it.first }
                }
                if (edges.size >= 3) add((edges + edges.first()).map { edgePoint(it, value) })
            }
        }
    }

    private fun cellSegments(i: Int, j: Int, value: (Int, Int) -> Double): List<Pair<Long, Long>> {
        val bottomLeft = value(i, j) < 0
        val bottomRight = value(i + 1, j) < 0
        val topRight = value(i + 1, j + 1) < 0
        val topLeft = value(i, j + 1) < 0
        val bottom = horizontalEdge(i, j)
        val top = horizontalEdge(i, j + 1)
        val left = verticalEdge(i, j)
        val right = verticalEdge(i + 1, j)
        val crossed = buildList {
            if (bottomLeft != bottomRight) add(bottom)
            if (bottomRight != topRight) add(right)
            if (topRight != topLeft) add(top)
            if (topLeft != bottomLeft) add(left)
        }
        if (crossed.size == 2) return listOf(crossed[0] to crossed[1])
        if (crossed.size != 4) return emptyList()
        // A saddle: the centre decides whether the inside corners connect through the cell
        val isCenterInside = (value(i, j) + value(i + 1, j) + value(i + 1, j + 1) + value(i, j + 1)) / 4 < 0
        val cutsBottomLeftAndTopRight = isCenterInside != bottomLeft
        return if (cutsBottomLeftAndTopRight) {
            listOf(bottom to left, right to top)
        } else {
            listOf(bottom to right, top to left)
        }
    }

    private fun edgePoint(edge: Long, value: (Int, Int) -> Double): PlanePoint {
        val isVertical = edge and 1L == 1L
        val index = (edge shr 1).toInt()
        val i = index % (columns + 1)
        val j = index / (columns + 1)
        val (i2, j2) = if (isVertical) i to j + 1 else i + 1 to j
        val from = value(i, j)
        val to = value(i2, j2)
        val fraction = from / (from - to)
        return PlanePoint(x(i) + (x(i2) - x(i)) * fraction, y(j) + (y(j2) - y(j)) * fraction)
    }

    private fun horizontalEdge(i: Int, j: Int): Long = (j.toLong() * (columns + 1) + i) shl 1

    private fun verticalEdge(i: Int, j: Int): Long = ((j.toLong() * (columns + 1) + i) shl 1) or 1L

    private fun x(i: Int) = originX + i * cellSize

    private fun y(j: Int) = originY + j * cellSize

    private fun column(x: Double) = floor((x - originX) / cellSize).toInt()

    private fun row(y: Double) = floor((y - originY) / cellSize).toInt()

    companion object {
        fun around(points: List<PlanePoint>, radius: Double): DistanceGrid {
            val minX = points.minOf { it.x }
            val maxX = points.maxOf { it.x }
            val minY = points.minOf { it.y }
            val maxY = points.maxOf { it.y }
            val extent = max(maxX - minX, maxY - minY) + 2 * radius
            val cellSize = max(radius / CELLS_PER_RADIUS, extent / MAX_CELLS_PER_SIDE)
            val margin = radius + 2 * cellSize
            val originX = minX - margin
            val originY = minY - margin
            return DistanceGrid(
                originX = originX,
                originY = originY,
                cellSize = cellSize,
                columns = ceil((maxX + margin - originX) / cellSize).toInt(),
                rows = ceil((maxY + margin - originY) / cellSize).toInt(),
                reach = radius + cellSize,
            )
        }
    }
}

private fun segmentDistance(
    x: Double,
    y: Double,
    from: PlanePoint,
    to: PlanePoint,
): Double {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val lengthSquared = dx * dx + dy * dy
    val t = if (lengthSquared ==
        0.0
    ) {
        0.0
    } else {
        (((x - from.x) * dx + (y - from.y) * dy) / lengthSquared).coerceIn(0.0, 1.0)
    }
    return hypot(x - (from.x + t * dx), y - (from.y + t * dy))
}

private fun List<PlanePoint>.signedArea(): Double = zipWithNext { a, b -> a.x * b.y - b.x * a.y }.sum() / 2

private fun List<PlanePoint>.oriented(counterClockwise: Boolean): List<PlanePoint> =
    if ((signedArea() > 0) == counterClockwise) this else reversed()

/**
 * Even-odd ray casting.
 */
private fun List<PlanePoint>.encloses(point: PlanePoint): Boolean {
    var inside = false
    zipWithNext { a, b ->
        if ((a.y > point.y) != (b.y > point.y) && point.x < (b.x - a.x) * (point.y - a.y) / (b.y - a.y) + a.x) {
            inside = !inside
        }
    }
    return inside
}
