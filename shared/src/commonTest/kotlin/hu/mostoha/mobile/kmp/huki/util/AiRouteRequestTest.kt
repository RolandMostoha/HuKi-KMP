package hu.mostoha.mobile.kmp.huki.util

import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.kmp.huki.model.domain.AiRouteIdea
import hu.mostoha.mobile.kmp.huki.model.domain.AiRouteIdeaGroup
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class AiRouteRequestTest {

    private val labels = (AiRouteIdea.entries.map { it.label to it.name } + AiRouteIdeaGroup.entries.map { it.title to it.name })
        .toMap()
    private val resolve = { id: StringResource -> labels.getValue(id) }

    @Test
    fun `Given a description and ideas - When built - Then the ideas follow as one line per group`() {
        val ideas = setOf(AiRouteIdea.SPRING, AiRouteIdea.EASY, AiRouteIdea.CAVE)

        val actual = AiRouteRequest.build(" 10 km in the Pilis ", ideas, resolve)

        actual shouldBe "10 km in the Pilis\n\nDIFFICULTY: EASY\nINCLUDE: SPRING, CAVE"
    }

    @Test
    fun `Given only ideas - When built - Then the request is the idea lines`() {
        val actual = AiRouteRequest.build("  ", setOf(AiRouteIdea.BY_CAR), resolve)

        actual shouldBe "ACCESS: BY_CAR"
    }

    @Test
    fun `Given a blank description and no ideas - When checked - Then the request is empty`() {
        AiRouteRequest.isEmpty(" ", emptySet()) shouldBe true
        AiRouteRequest.isEmpty(" ", setOf(AiRouteIdea.CAVE)) shouldBe false
    }
}
