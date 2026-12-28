package hu.mostoha.mobile.kmp.huki.offline

import com.mapbox.maps.Style
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import io.kotest.matchers.shouldBe
import org.junit.Test

class MapboxStyleUriTest {

    @Test
    fun `Given Mapbox base layers - When mapboxStyleUri - Then it is the style the map loads`() {
        val actual = BaseLayer.entries.associateWith { it.mapboxStyleUri }

        actual shouldBe mapOf(
            BaseLayer.OUTDOORS to Style.OUTDOORS,
            BaseLayer.CITY to Style.STANDARD,
            BaseLayer.SATELLITE to Style.STANDARD_SATELLITE,
            BaseLayer.TUHU to null,
            BaseLayer.MAPNIK to null,
            BaseLayer.OPEN_TOPO to null,
        )
    }
}
