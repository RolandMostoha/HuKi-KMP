package hu.mostoha.mobile.kmp.huki.repository

import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class DefaultIncomingLinkStoreTest {
    private val clock = FakeClock()
    private val store = DefaultIncomingLinkStore(clock)

    @Test
    fun `Given no AI handoff - When isAwaitingAiRoute - Then false`() {
        store.isAwaitingAiRoute() shouldBe false
    }

    @Test
    fun `Given an AI handoff - When the user returns within the window - Then true`() {
        store.markAiRouteHandoff()
        clock.advance(59.minutes)

        store.isAwaitingAiRoute() shouldBe true
    }

    @Test
    fun `Given an AI handoff - When the window passed - Then false`() {
        store.markAiRouteHandoff()
        clock.advance(IncomingLinkStore.AI_ROUTE_HANDOFF_WINDOW)

        store.isAwaitingAiRoute() shouldBe false
    }

    @Test
    fun `Given an AI handoff - When cleared - Then false`() {
        store.markAiRouteHandoff()

        store.clearAiRouteHandoff()

        store.isAwaitingAiRoute() shouldBe false
    }

    private class FakeClock : Clock {
        private var now = Instant.fromEpochMilliseconds(0)

        override fun now(): Instant = now

        fun advance(duration: Duration) {
            now += duration
        }
    }
}
