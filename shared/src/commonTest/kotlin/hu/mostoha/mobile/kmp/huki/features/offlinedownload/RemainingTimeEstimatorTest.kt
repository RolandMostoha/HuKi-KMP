package hu.mostoha.mobile.kmp.huki.features.offlinedownload

import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RemainingTimeEstimatorTest {

    private val clock = MutableClock()
    private val estimator = RemainingTimeEstimator(clock)

    @Test
    fun `Given steady pace - When estimated - Then the rest takes the same pace`() {
        estimator.remaining(ID, mapOf(LAYER to 0.2f))
        clock.now += 10.seconds

        val actual = estimator.remaining(ID, mapOf(LAYER to 0.4f))

        actual shouldBe 30.seconds
    }

    @Test
    fun `Given first progress - When estimated - Then it is unknown`() {
        val actual = estimator.remaining(ID, mapOf(LAYER to 0.2f))

        actual shouldBe null
    }

    @Test
    fun `Given too short a run - When estimated - Then it is unknown`() {
        estimator.remaining(ID, mapOf(LAYER to 0.2f))
        clock.now += 2.seconds

        val actual = estimator.remaining(ID, mapOf(LAYER to 0.5f))

        actual shouldBe null
    }

    @Test
    fun `Given another download - When estimated - Then it measures from its own start`() {
        estimator.remaining(ID, mapOf(LAYER to 0.2f))
        clock.now += 10.seconds

        val actual = estimator.remaining("other", mapOf(LAYER to 0.4f))

        actual shouldBe null
    }

    @Test
    fun `Given reset after a stop - When estimated - Then it measures from the restart`() {
        estimator.remaining(ID, mapOf(LAYER to 0.2f))
        clock.now += 60.seconds
        estimator.reset()

        estimator.remaining(ID, mapOf(LAYER to 0.2f))
        clock.now += 10.seconds
        val actual = estimator.remaining(ID, mapOf(LAYER to 0.4f))

        actual shouldBe 30.seconds
    }

    @Test
    fun `Given layers at different paces - When estimated - Then the slowest layer sets the time`() {
        estimator.remaining(ID, mapOf(LAYER to 0.25f, OTHER_LAYER to 0.25f))
        clock.now += 10.seconds

        val actual = estimator.remaining(ID, mapOf(LAYER to 0.75f, OTHER_LAYER to 0.5f))

        actual shouldBe 20.seconds
    }

    @Test
    fun `Given a fast layer finished - When estimated - Then only the unfinished layers count`() {
        estimator.remaining(ID, mapOf(LAYER to 0.5f, OTHER_LAYER to 0.25f))
        clock.now += 10.seconds

        val actual = estimator.remaining(ID, mapOf(OTHER_LAYER to 0.5f))

        actual shouldBe 20.seconds
    }

    @Test
    fun `Given a layer without a steady pace yet - When estimated - Then it is unknown`() {
        estimator.remaining(ID, mapOf(LAYER to 0.2f, OTHER_LAYER to 0.1f))
        clock.now += 10.seconds

        val actual = estimator.remaining(ID, mapOf(LAYER to 0.6f, OTHER_LAYER to 0.11f))

        actual shouldBe null
    }

    private class MutableClock : Clock {
        var now: Instant = Instant.fromEpochSeconds(1_000)

        override fun now(): Instant = now
    }

    private companion object {
        const val ID = "area"
        const val LAYER = "hiking"
        const val OTHER_LAYER = "cycling"
    }
}
