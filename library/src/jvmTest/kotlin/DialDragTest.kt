package com.sinasamaki.chroma.dial

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Drives [Dial] with real pointer events. Angles are clock angles: 0 = 12 o'clock, 90 = 3 o'clock. */
@OptIn(ExperimentalComposeUiApi::class)
class DialDragTest {

    private class Harness(private val scene: ImageComposeScene) {
        private var timeMs = 0L
        private var angle = 0f

        /** Diameter of the dial being touched, which sits in the top left corner of the scene. */
        var dialSize = 200f

        fun frame(count: Int = 1) = repeat(count) {
            timeMs += 16
            scene.render(timeMs * 1_000_000L)
        }

        private fun send(type: PointerEventType) {
            val radius = dialSize / 2f - 10f // Middle of the 20px thumb.
            val radians = (angle - 90f) * PI.toFloat() / 180f
            // A mouse, because touch slop would swallow the first degrees of every drag.
            scene.sendPointerEvent(
                eventType = type,
                position = Offset(dialSize / 2f + radius * cos(radians), dialSize / 2f + radius * sin(radians)),
                timeMillis = timeMs,
                type = PointerType.Mouse,
            )
            frame()
        }

        private var startsDrag = false

        fun press(at: Float) {
            angle = at
            startsDrag = true
            send(PointerEventType.Press)
        }

        /** Turns to [to] in steps of at most 5°. Goes past 360 or below 0 to cross 12 o'clock. */
        fun turn(to: Float) {
            if (startsDrag) {
                // The move that starts a drag is consumed by the gesture detector and doesn't turn
                // the dial, so make it a tiny one.
                startsDrag = false
                angle += if (to > angle) 0.5f else -0.5f
                send(PointerEventType.Move)
            }
            val from = angle
            val steps = ceil(abs(to - from) / 5f).toInt()
            for (i in 1..steps) {
                angle = from + (to - from) * i / steps
                send(PointerEventType.Move)
            }
        }

        fun release() = send(PointerEventType.Release)

        fun drag(from: Float, to: Float) {
            press(from)
            turn(to)
            release()
        }
    }

    private fun test(content: @Composable () -> Unit, block: Harness.() -> Unit) {
        val scene = ImageComposeScene(width = 400, height = 400, density = Density(1f), content = content)
        try {
            Harness(scene).apply { frame(3) }.block()
        } finally {
            scene.close()
        }
    }

    private val dialModifier = Modifier.size(200.dp)
    private val thumb: @Composable (DialState) -> Unit = { Box(Modifier.size(20.dp)) }
    private val track: @Composable (DialState) -> Unit = {}

    @Test
    fun followsThePointer() {
        val state = DialState()
        test({ Dial(state, dialModifier, sweepDegrees = 270f, valueRange = 0f..300f, thumb = thumb, track = track) }) {
            drag(from = 0f, to = 90f)
            assertEquals(90f, state.degree, 1f)
            assertEquals(100f, state.mappedValue, 1.5f)
            drag(from = 90f, to = 30f)
            assertEquals(30f, state.degree, 1f)
        }
    }

    @Test
    fun crossesEveryQuadrantWithoutJumping() {
        val state = DialState()
        val seen = mutableListOf(0f)
        test({
            Dial(
                state, dialModifier, startDegrees = 180f, sweepDegrees = 350f,
                onDegreeChange = { seen += it }, thumb = thumb, track = track,
            )
        }) {
            drag(from = 180f, to = 520f)
            assertEquals(340f, state.degree, 1f)
            assertTrue(seen.zipWithNext().all { (a, b) -> b - a in 0f..8f }, "jumped: $seen")
        }
    }

    @Test
    fun keepsCountingPastOneTurn() {
        val state = DialState()
        test({ Dial(state, dialModifier, sweepDegrees = 1080f, thumb = thumb, track = track) }) {
            drag(from = 0f, to = 800f)
            assertEquals(800f, state.degree, 1f)
            drag(from = 800f, to = 350f)
            assertEquals(350f, state.degree, 2f)
        }
    }

    @Test
    fun counterclockwiseTurnsTheOtherWay() {
        val state = DialState()
        test({ Dial(state, dialModifier, sweepDegrees = 270f, clockwise = false, thumb = thumb, track = track) }) {
            drag(from = 0f, to = -100f)
            assertEquals(100f, state.degree, 1f)
        }
    }

    @Test
    fun intervalOnlyStopsOnDetents() {
        val state = DialState()
        val seen = mutableListOf<Float>()
        test({
            Dial(
                state, dialModifier, sweepDegrees = 270f, interval = 30f,
                onDegreeChange = { seen += it }, thumb = thumb, track = track,
            )
        }) {
            drag(from = 0f, to = 100f)
            assertEquals(listOf(30f, 60f, 90f), seen)
        }
    }

    @Test
    fun stepsDivideTheSweep() {
        val state = DialState()
        val seen = mutableListOf<Float>()
        test({
            Dial(
                state, dialModifier, sweepDegrees = 200f, steps = 4,
                onDegreeChange = { seen += it }, thumb = thumb, track = track,
            )
        }) {
            drag(from = 0f, to = 200f)
            assertEquals(listOf(50f, 100f, 150f, 200f), seen)
        }
    }

    @Test
    fun overshootsPastTheEndThenSpringsBack() {
        val state = DialState()
        test({ Dial(state, dialModifier, sweepDegrees = 90f, thumb = thumb, track = track) }) {
            press(0f)
            turn(130f)
            assertEquals(90f, state.degree)
            assertTrue(state.overshootDegrees in 1f..40f, "overshoot ${state.overshootDegrees}")
            release()
            frame(200)
            assertEquals(90f, state.degree)
            assertEquals(0f, state.overshootDegrees, 0.01f)
        }
    }

    @Test
    fun loopWrapsInsteadOfOvershooting() {
        val state = DialState()
        test({ Dial(state, dialModifier, loop = true, thumb = thumb, track = track) }) {
            press(0f)
            turn(-30f)
            assertEquals(330f, state.degree, 1f)
            assertEquals(0f, state.overshootDegrees)
            turn(40f)
            assertEquals(40f, state.degree, 1f)
            release()
        }
    }

    @Test
    fun disabledIgnoresDrag() {
        val state = DialState()
        test({ Dial(state, dialModifier, enabled = false, thumb = thumb, track = track) }) {
            drag(from = 0f, to = 90f)
            assertEquals(0f, state.degree)
        }
    }

    @Test
    fun finishedFiresOnceOnRelease() {
        val state = DialState()
        var finished = 0
        test({
            Dial(state, dialModifier, onDegreeChangeFinished = { finished++ }, thumb = thumb, track = track)
        }) {
            press(0f)
            turn(90f)
            assertEquals(0, finished)
            release()
            frame(5)
            assertEquals(1, finished)
        }
    }

    @Test
    fun controlledDialReportsToTheCaller() {
        var degree by mutableFloatStateOf(20f)
        test({ Dial(degree, { degree = it }, dialModifier, sweepDegrees = 270f, thumb = thumb, track = track) }) {
            drag(from = 20f, to = 120f)
            assertEquals(120f, degree, 1f)
        }
    }

    @Test
    fun followsThePointerAfterAResize() {
        val state = DialState()
        var size by mutableStateOf(200.dp)
        test({ Dial(state, Modifier.size(size), sweepDegrees = 270f, thumb = thumb, track = track) }) {
            size = 400.dp
            dialSize = 400f
            frame(3)
            drag(from = 0f, to = 90f)
            assertEquals(90f, state.degree, 1f)
        }
    }
}
