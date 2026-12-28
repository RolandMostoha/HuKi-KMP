package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.theme.HikingVectorStyle
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test

class HikingOfflineStyleTest {

    @Test
    fun `Given offline style - When parsed - Then its only source is the hiking tileset`() {
        val sources = Json.parseToJsonElement(HikingOfflineStyle.json).jsonObject.getValue("sources").jsonObject

        val actual = sources.mapValues { (_, source) -> source.jsonObject.getValue("url").jsonPrimitive.content }

        actual shouldBe mapOf(HikingVectorStyle.SOURCE_ID to HikingVectorStyle.TILESET_URL)
    }

    @Test
    fun `Given URLs - When isStyleUrl - Then only the offline style matches also with a query`() {
        val urls = listOf(HikingOfflineStyle.URL, "${HikingOfflineStyle.URL}?sku=1", "https://huki.hu/place")

        val actual = urls.map { HikingOfflineStyle.isStyleUrl(it) }

        actual shouldBe listOf(true, true, false)
    }
}
