package com.sinasamaki.chroma.dial

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DialMappedValueTest {

    private class FakeClock : MonotonicFrameClock {
        var nanos = 0L
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            yield()
            nanos += 16_000_000L
            return onFrame(nanos)
        }
    }

    private fun DialState.configure(
        range: ClosedFloatingPointRange<Float> = 16f..28f,
        sweep: Float = 270f,
        clockwise: Boolean = true,
        loop: Boolean = false,
    ) = apply {
        applyConfig(
            startDegrees = 225f,
            sweepDegrees = sweep,
            interval = 0f,
            layout = DialLayout(),
            valueRange = range,
            clockwise = clockwise,
            enabled = true,
            overshootDecay = 0.5f,
            overshootAnimationSpec = tween(),
            fling = null,
            onDegreeChangeFinished = null,
            loop = loop,
        )
        onValueChange = { degree = it }
    }

    @Test
    fun initialValueResolvesAgainstTheDialsRangeAndSweep() {
        val s = DialState(initialMappedValue = 19f)
        assertEquals(19f, s.mappedValue, "readable before a dial configures it")
        s.configure()
        assertEquals(67.5f, s.degree, 0.001f)
        assertEquals(19f, s.mappedValue, 0.001f)
    }

    @Test
    fun initialValueWinsOverInitialDegree() {
        assertEquals(67.5f, DialState(200f, 19f).configure().degree, 0.001f)
        assertEquals(200f, DialState(200f).configure().degree)
    }

    @Test
    fun initialValueIsAppliedOnlyOnce() {
        val s = DialState(initialMappedValue = 19f).configure()
        s.degree = 200f
        s.configure()
        assertEquals(200f, s.degree)
        s.configure(range = 0f..100f)
        assertEquals(200f, s.degree, "changing the range keeps the position")
    }

    @Test
    fun outOfRangeValuesClamp() {
        assertEquals(270f, DialState(initialMappedValue = 99f).configure().degree)
        assertEquals(0f, DialState(initialMappedValue = -99f).configure().degree)
        val s = DialState().configure()
        s.mappedValue = 99f
        assertEquals(270f, s.degree)
    }

    @Test
    fun settingValueRoundTrips() {
        for (range in listOf(16f..28f, -20f..20f, 0f..1000f, 28f..16f)) {
            for (sweep in listOf(180f, 270f, 275f, 1440f)) {
                for (clockwise in listOf(true, false)) {
                    val s = DialState().configure(range, sweep, clockwise)
                    for (v in minOf(range.start, range.endInclusive).toInt()..maxOf(range.start, range.endInclusive).toInt()) {
                        s.mappedValue = v.toFloat()
                        assertEquals(v, s.mappedValue.roundToInt(), "$range over $sweep")
                    }
                }
            }
        }
    }

    @Test
    fun emptyRangeStaysAtTheStart() {
        val s = DialState(initialMappedValue = 5f).configure(range = 5f..5f)
        assertEquals(0f, s.degree)
        assertEquals(5f, s.mappedValue)
    }

    @Test
    fun loopTreatsTheEndAsTheStart() {
        val s = DialState(initialMappedValue = 12f).configure(range = 0f..12f, sweep = 360f, loop = true)
        assertEquals(0f, s.degree)
    }

    @Test
    fun lastWriteBeforeConfigurationWins() {
        val byDegree = DialState(initialMappedValue = 19f)
        byDegree.degree = 200f
        assertEquals(200f, byDegree.configure().degree)
        val byValue = DialState(initialDegree = 200f)
        byValue.mappedValue = 19f
        assertEquals(67.5f, byValue.configure().degree, 0.001f)
    }

    @Test
    fun animatesToValue() = runBlocking(FakeClock()) {
        val s = DialState(initialMappedValue = 16f).configure()
        val seen = mutableListOf<Float>()
        s.onValueChange = { s.degree = it; seen += s.mappedValue }
        s.animateToMappedValue(22f, tween(200))
        assertEquals(22f, s.mappedValue, 0.001f)
        assertTrue(seen.any { it > 17f && it < 21f }, "moved through the middle: $seen")
    }

    @Test
    fun animatingBeforeADialExistsSetsTheStart() = runBlocking(FakeClock()) {
        val s = DialState()
        s.animateToMappedValue(19f)
        assertEquals(67.5f, s.configure().degree, 0.001f)
    }

    @Test
    fun worksThroughTheComposables() {
        lateinit var plain: DialState
        lateinit var preset: DialState
        lateinit var animated: DialState
        val scene = ImageComposeScene(300, 300) {
            plain = rememberDialState(initialMappedValue = 21f)
            Dial(state = plain, modifier = Modifier.size(100.dp), sweepDegrees = 270f, steps = 24, valueRange = 16f..28f)
            preset = rememberDialState(initialMappedValue = 40f)
            TubeDial(state = preset)
            animated = rememberDialState()
            MaterialDial(state = animated, valueRange = 0f..10f)
            LaunchedEffect(Unit) { animated.animateToMappedValue(5f, tween(100)) }
        }
        try {
            for (frame in 0..20) scene.render(frame * 16_000_000L).close()
            assertEquals(112.5f, plain.degree, 0.001f)
            assertEquals(108f, preset.degree, 0.001f)
            assertEquals(5f, animated.mappedValue, 0.001f)
        } finally {
            scene.close()
        }
    }
}
