package com.sinasamaki.chroma.dial

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TubeDialColorsTest {

    private val four = TubeDialColors.default()

    /** Equal to within one 8-bit step per channel; lerp goes through Oklab, so stops can be off by one. */
    private fun assertClose(expected: Color, actual: Color) {
        val close = listOf(
            expected.red - actual.red,
            expected.green - actual.green,
            expected.blue - actual.blue,
            expected.alpha - actual.alpha,
        ).all { abs(it) <= 1.5f / 255f }
        assertTrue(close, "expected $expected but was $actual")
    }

    @Test
    fun oneColorIsFlat() {
        val colors = TubeDialColors.default(glowColors = listOf(Amber400))
        listOf(0f, 0.3f, 1f).forEach { assertEquals(Amber400, colors.glowFor(it)) }
    }

    @Test
    fun twoColorsRamp() {
        val colors = TubeDialColors.default(glowColors = listOf(Cyan400, Violet500))
        assertClose(Cyan400, colors.glowFor(0f))
        assertClose(lerp(Cyan400, Violet500, 0.5f), colors.glowFor(0.5f))
        assertClose(Violet500, colors.glowFor(1f))
    }

    @Test
    fun stopsAreEvenlySpaced() {
        assertClose(Lime500, four.glowFor(0f))
        assertClose(Yellow400, four.glowFor(1f / 3f))
        assertClose(Orange400, four.glowFor(2f / 3f))
        assertClose(Red600, four.glowFor(1f))
        assertClose(lerp(Yellow400, Orange400, 0.5f), four.glowFor(0.5f))
    }

    @Test
    fun valuesOutsideTheRangeClamp() {
        assertClose(Lime500, four.glowFor(-0.5f))
        assertClose(Red600, four.glowFor(1.5f))
    }

    @Test
    fun emptyListIsRejected() {
        assertFailsWith<IllegalArgumentException> { TubeDialColors.default(glowColors = emptyList()) }
    }
}
