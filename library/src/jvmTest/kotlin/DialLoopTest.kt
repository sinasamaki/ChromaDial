package com.sinasamaki.chroma.dial

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DialLoopTest {

    private class FakeClock : MonotonicFrameClock {
        var nanos = 0L
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            yield()
            nanos += 16_000_000L
            return onFrame(nanos)
        }
    }

    private fun state(
        initial: Float = 100f,
        sweep: Float = 360f,
        interval: Float = 0f,
        loop: Boolean = true,
        fling: DialFling? = DialFling.Default,
    ) = DialState(initialDegree = initial).apply {
        applyConfig(
            startDegrees = 0f,
            sweepDegrees = sweep,
            interval = interval,
            layout = DialLayout(),
            valueRange = 0f..1f,
            clockwise = true,
            enabled = true,
            overshootDecay = 0.5f,
            overshootAnimationSpec = spring(),
            fling = fling,
            onDegreeChangeFinished = null,
            loop = loop,
        )
        onValueChange = { degree = it }
    }

    @Test
    fun wrapsIntoRange() {
        val s = state()
        assertEquals(10f, s.wrap(370f))
        assertEquals(350f, s.wrap(-10f))
        assertEquals(0f, s.wrap(360f))
        assertEquals(0f, s.wrap(720f))
    }

    @Test
    fun configWrapsInitialDegree() {
        assertEquals(40f, state(initial = 400f).degree)
        assertEquals(360f, state(initial = 400f, loop = false).degree)
    }

    @Test
    fun endAndStartAreOneDetent() {
        val s = state(interval = 30f)
        assertEquals(0f, s.calculateSnappedValue(359f))
        assertEquals(0f, s.calculateSnappedValue(361f))
        assertEquals(330f, s.calculateSnappedValue(-25f))
        // Interval that doesn't divide the sweep: the seam is still a detent, never 360.
        val odd = state(interval = 50f)
        assertEquals(350f, odd.calculateSnappedValue(354f))
        assertEquals(0f, odd.calculateSnappedValue(357f))
    }

    @Test
    fun flingCrossesTheSeamWithoutOvershoot() = runBlocking(FakeClock()) {
        val s = state(initial = 300f)
        var peakOvershoot = 0f
        val job = async { s.release(300f, 600f) }
        while (job.isActive) { peakOvershoot = maxOf(peakOvershoot, kotlin.math.abs(s.overshootDegrees)); yield() }
        assertTrue(job.await())
        assertEquals(0f, peakOvershoot)
        // exponentialDecay travels velocity / 4.2 degrees.
        assertEquals((300f + 600f / 4.2f) % 360f, s.degree, 2f)
    }

    @Test
    fun bouncyAnimateToStaysInRange() = runBlocking(FakeClock()) {
        val s = state(initial = 200f, loop = false, sweep = 270f)
        val seen = mutableListOf<Float>()
        s.onValueChange = { s.degree = it; seen += it }
        s.animateTo(0f, spring(dampingRatio = 0.2f, stiffness = 200f))
        assertTrue(seen.all { it in 0f..270f }, "left the range: ${seen.filter { it !in 0f..270f }}")
        assertEquals(0f, s.degree)
    }

    @Test
    fun animateToTakesTheShortWay() = runBlocking(FakeClock()) {
        val s = state(initial = 350f)
        val seen = mutableListOf<Float>()
        s.onValueChange = { s.degree = it; seen += it }
        s.animateTo(20f, tween(200))
        assertEquals(20f, s.degree, 0.01f)
        // Went 350 → 0 → 20 across the seam, never back through the middle of the dial.
        assertTrue(seen.any { it > 350f }, "crossed the seam")
        assertTrue(seen.none { it > 20.01f && it < 350f }, "no long way round: $seen")
    }
}
