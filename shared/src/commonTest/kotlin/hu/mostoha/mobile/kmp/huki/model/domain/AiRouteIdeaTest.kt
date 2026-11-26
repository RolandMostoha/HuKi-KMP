package hu.mostoha.mobile.kmp.huki.model.domain

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class AiRouteIdeaTest {

    @Test
    fun `Given an idea of a single-select group - When another one of the group is toggled - Then it replaces it`() {
        val selected = setOf(AiRouteIdea.BY_CAR, AiRouteIdea.EASY)

        val actual = selected.toggle(AiRouteIdea.CHALLENGING)

        actual shouldBe setOf(AiRouteIdea.BY_CAR, AiRouteIdea.CHALLENGING)
    }

    @Test
    fun `Given ideas of the multi-select group - When another one is toggled - Then both stay selected`() {
        val selected = setOf(AiRouteIdea.SPRING)

        val actual = selected.toggle(AiRouteIdea.CAVE)

        actual shouldBe setOf(AiRouteIdea.SPRING, AiRouteIdea.CAVE)
    }

    @Test
    fun `Given a selected idea - When it is toggled - Then it is deselected`() {
        val selected = setOf(AiRouteIdea.BY_CAR, AiRouteIdea.CAVE)

        val actual = selected.toggle(AiRouteIdea.BY_CAR)

        actual shouldBe setOf(AiRouteIdea.CAVE)
    }

    @Test
    fun `Given selected ideas - When grouped - Then the groups and ideas keep the display order`() {
        val selected = setOf(AiRouteIdea.CAVE, AiRouteIdea.BY_CAR, AiRouteIdea.SPRING)

        val actual = selected.byGroup()

        actual shouldBe mapOf(
            AiRouteIdeaGroup.ACCESS to listOf(AiRouteIdea.BY_CAR),
            AiRouteIdeaGroup.INCLUDE to listOf(AiRouteIdea.SPRING, AiRouteIdea.CAVE),
        )
    }
}
