package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.db.OfflineAreaEntity
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.util.downloadableRasterLayers
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.maplibre.spatialk.units.extensions.kilometers
import kotlin.test.Test
import kotlin.time.Instant

class OfflineAreaMapperTest {

    @Test
    fun `Given area - When mapped to an entity and back - Then it is unchanged`() {
        val actual = AREA.toOfflineAreaEntity().toOfflineArea(RASTER_LAYERS)

        actual shouldBe AREA
    }

    @Test
    fun `Given entity with unknown and non-Mapbox layer ids - When toOfflineArea - Then they are left out`() {
        val entity = AREA.toOfflineAreaEntity().copy(layerIds = "mapbox:OUTDOORS,mapbox:TUHU,tileset:gone,tileset:tuhu,raster:turistautak,raster:opentopo")

        val actual = entity.toOfflineArea(RASTER_LAYERS)?.layers?.map { it.id }

        actual shouldBe listOf("mapbox:OUTDOORS", "raster:opentopo")
    }

    @Test
    fun `Given entity with unknown kind - When toOfflineArea - Then it is null`() {
        val entity: OfflineAreaEntity = AREA.toOfflineAreaEntity().copy(kind = "ROUTE")

        entity.toOfflineArea(RASTER_LAYERS).shouldBeNull()
    }

    companion object {
        private val RASTER_LAYERS = downloadableRasterLayers()
        private val AREA = OfflineArea(
            id = "area",
            kind = OfflineAreaKind.GPX,
            sourceReference = "file:///gpx/smoke.gpx",
            name = "Smoke",
            corridorRadius = 1.5.kilometers,
            layers = listOf(
                OfflineLayer.MapboxStyle(BaseLayer.OUTDOORS),
                OfflineLayer.MapboxTileset(OverlayLayer.TURISTAUTAK),
                OfflineLayer.Raster(RASTER_LAYERS.first { it.layerKey == "freemap-hiking" }),
            ),
            status = OfflineAreaStatus.COMPLETE,
            createdAt = Instant.fromEpochMilliseconds(1_765_000_000_000),
            downloadedAt = Instant.fromEpochMilliseconds(1_766_000_000_000),
        )
    }
}
