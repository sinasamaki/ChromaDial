package com.sinasamaki.chroma.dial

import androidx.compose.animation.core.spring
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DialFlingTest {

    private class FakeClock : MonotonicFrameClock {
        var nanos = 0L
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            yield()
            nanos += 16_000_000L
            return onFrame(nanos)
        }
    }

    private fun state(sweep: Float = 270f, interval: Float = 0f, fling: DialFling? = DialFling.Default) =
        DialState(initialDegree = 100f).apply {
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
            )
            onValueChange = { degree = it }
        }

    @Test
    fun flingCarriesOnAndDecays() = runBlocking(FakeClock()) {
        val s = state(sweep = 3600f)
        var sawFlinging = false
        val job = async { s.release(100f, 400f) }
        while (job.isActive) { if (s.isFlinging) sawFlinging = true; yield() }
        assertTrue(job.await())
        assertTrue(sawFlinging)
        assertFalse(s.isFlinging)
        assertEquals(100f + 400f / 4.2f, s.degree, 2f)
    }

    @Test
    fun slowReleaseDoesNotFling() = runBlocking(FakeClock()) {
        val s = state()
        assertTrue(s.release(100f, 20f))
        assertEquals(100f, s.degree)
    }

    @Test
    fun noFlingWhenDisabled() = runBlocking(FakeClock()) {
        val s = state(fling = null)
        assertTrue(s.release(100f, 2000f))
        assertEquals(100f, s.degree)
    }

    @Test
    fun flingIntoEndCarriesIntoOvershoot() = runBlocking(FakeClock()) {
        fun peakOvershoot(velocity: Float): Float = runBlocking(FakeClock()) {
            val s = state()
            var peak = 0f
            val job = async { s.release(100f, velocity) }
            while (job.isActive) { peak = maxOf(peak, s.overshootDegrees); yield() }
            assertEquals(270f, s.degree)
            assertEquals(0f, s.overshootDegrees, 0.01f)
            peak
        }
        val slow = peakOvershoot(1500f)
        val fast = peakOvershoot(4000f)
        assertTrue(slow > 0.5f, "slow peak $slow")
        assertTrue(fast > slow, "fast $fast vs slow $slow")
    }

    @Test
    fun flingSnapsToInterval() = runBlocking(FakeClock()) {
        val s = state(sweep = 3600f, interval = 30f)
        s.release(100f, 500f)
        assertEquals(0f, s.degree % 30f)
    }

    @Test
    fun animateToInterruptsFling() = runBlocking(FakeClock()) {
        val s = state(sweep = 3600f)
        val fling = async { s.release(100f, 3000f) }
        repeat(5) { yield() }
        s.animateTo(50f)
        assertFalse(fling.await())
        assertEquals(50f, s.degree)
    }
}
