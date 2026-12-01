package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.AiAssistant
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldEndWith
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith
import kotlin.test.Test

class AiRoutePromptTest {

    @Test
    fun `Given a request - When built for ChatGPT - Then the request comes first and it asks for a direct route link`() {
        val request = "10 km-es kör a Pilisben"

        val actual = AiRoutePrompt.build(AiAssistant.CHATGPT, request)

        actual shouldStartWith "[User Request]\n$request\n\n[HuKi AI Instructions]"
        actual shouldContain "https://huki.hu/route?v=1"
        actual shouldContain "as a plain clickable URL"
        actual shouldNotContain "huki.hu/route-planner/import"
    }

    @Test
    fun `Given a request - When built for Gemini - Then the request comes last and it asks for the import link`() {
        val request = "10 km-es kör a Pilisben"

        val actual = AiRoutePrompt.build(AiAssistant.GEMINI, request)

        actual shouldContain "never add the route to it"
        actual shouldStartWith "[HuKi AI Instructions]"
        actual shouldContain "https://huki.hu/route-planner/import"
        actual shouldEndWith "No route link: no steps.\n\n[User Request]\n$request"
    }

    @Test
    fun `Given a request with surrounding whitespace - When built - Then the request is trimmed`() {
        val actual = AiRoutePrompt.build(AiAssistant.CHATGPT, "\n  Túra a Kő-hegyre  \n")

        actual shouldStartWith "[User Request]\nTúra a Kő-hegyre\n\n"
    }

    @Test
    fun `Given any assistant - When built - Then circular hikes get a stop on a different trail for the way back`() {
        AiAssistant.entries.forEach { assistant ->
            val actual = AiRoutePrompt.build(assistant, "10 km-es kör")

            actual shouldContain "add at least one stop on the\n   way back (a spring, hut, rock or village on the return trail)"
        }
    }

    @Test
    fun `Given an ideas only request - When built - Then the assistant asks for the area and picks the rest`() {
        AiAssistant.entries.forEach { assistant ->
            val actual = AiRoutePrompt.build(assistant, "Nehézség: Könnyű\nÚtközben: Kilátópont")

            actual shouldContain "No area given: ask where. Other details left out (length, difficulty): choose fitting ones"
        }
    }

    @Test
    fun `Given any assistant - When built - Then an unverified stop is left to the assistant instead of refusing`() {
        AiAssistant.entries.forEach { assistant ->
            val actual = AiRoutePrompt.build(assistant, "10 km-es kör")

            actual shouldContain "a close estimate on the\n   place itself works"
            actual shouldNotContain "never estimate"
        }
    }

    @Test
    fun `Given a request - When built for another assistant - Then it uses the direct link format`() {
        val request = "10 km-es kör a Pilisben"

        val actual = AiRoutePrompt.buildForOtherAssistant(request)

        actual shouldBe AiRoutePrompt.build(AiAssistant.CHATGPT, request)
    }
}
