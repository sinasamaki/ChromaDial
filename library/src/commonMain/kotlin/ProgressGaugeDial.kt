package com.sinasamaki.chroma.dial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Colors for [ProgressGaugeDial].
 *
 * @param activeTickColor Middle of each tick inside the active range.
 * @param activeTickTipColor Both ends of each tick inside the active range.
 * @param inactiveTickColor Ticks outside the active range.
 * @param thumbColor Top of the thumb's fill gradient.
 * @param thumbGlowColor Bottom of the thumb's fill gradient.
 * @param thumbBorderColor The thumb's border.
 * @param valueColor The value text under the arc.
 */
@Immutable
public data class ProgressGaugeDialColors(
    val activeTickColor: Color,
    val activeTickTipColor: Color,
    val inactiveTickColor: Color,
    val thumbColor: Color,
    val thumbGlowColor: Color,
    val thumbBorderColor: Color,
    val valueColor: Color,
) {
    public companion object {
        /** Green ticks with yellow tips on a dark zinc gauge. */
        public fun default(
            activeTickColor: Color = Green500,
            activeTickTipColor: Color = Yellow200,
            inactiveTickColor: Color = Zinc700,
            thumbColor: Color = Zinc950,
            thumbGlowColor: Color = Green950,
            thumbBorderColor: Color = Green400,
            valueColor: Color = Green400,
        ): ProgressGaugeDialColors = ProgressGaugeDialColors(
            activeTickColor = activeTickColor,
            activeTickTipColor = activeTickTipColor,
            inactiveTickColor = inactiveTickColor,
            thumbColor = thumbColor,
            thumbGlowColor = thumbGlowColor,
            thumbBorderColor = thumbBorderColor,
            valueColor = valueColor,
        )
    }
}

/**
 * A ready-made semicircle gauge: a fan of ticks that light up as the thumb moves, with the value
 * printed under the arc.
 *
 * The dial is twice as wide as it is tall and turns 180° from left to right. Size it with
 * [modifier]; it defaults to 200 × 100dp.
 *
 * @param state Holds the dial position. Read [DialState.value] or [DialState.mappedValue].
 * @param valueRange The range [DialState.mappedValue] maps to.
 * @param interval Snap interval in degrees, 0 for continuous.
 * @param fling Momentum after a quick release, or null for none. See [DialFling].
 * @param valueText The text under the arc. Defaults to the percentage.
 */
@Composable
public fun ProgressGaugeDial(
    state: DialState = rememberDialState(),
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    interval: Float = 0f,
    enabled: Boolean = true,
    fling: DialFling? = null,
    onDegreeChange: ((Float) -> Unit)? = null,
    onDegreeChangeFinished: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    colors: ProgressGaugeDialColors = ProgressGaugeDialColors.default(),
    valueText: (DialState) -> String = { "${(it.value * 100).roundToInt()}" },
) {
    Dial(
        state = state,
        modifier = modifier.size(200.dp, 100.dp),
        startDegrees = 270f,
        sweepDegrees = 180f,
        interval = interval,
        layout = DialLayout(
            radiusMode = RadiusMode.HEIGHT,
            radiusFraction = 1f,
            center = Offset(0.5f, 1f),
        ),
        valueRange = valueRange,
        enabled = enabled,
        fling = fling,
        onDegreeChange = onDegreeChange,
        onDegreeChangeFinished = onDegreeChangeFinished,
        interactionSource = interactionSource,
        thumb = { ProgressGaugeThumb(colors) },
        track = { s -> ProgressGaugeTrack(s, colors, valueText) },
    )
}

@Composable
private fun ProgressGaugeThumb(colors: ProgressGaugeDialColors) {
    Box(
        Modifier
            .size(32.dp)
            .background(Brush.verticalGradient(listOf(colors.thumbColor, colors.thumbGlowColor)), CircleShape)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(colors.thumbBorderColor, colors.thumbGlowColor)),
                shape = CircleShape,
            )
    )
}

@Composable
private fun ProgressGaugeTrack(
    state: DialState,
    colors: ProgressGaugeDialColors,
    valueText: (DialState) -> String,
) {
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val overshoot = state.overshootDegrees
                val tickHalf = 20f
                drawEveryInterval(
                    interval = 180f / 51f,
                    startDegrees = state.startDegrees + minOf(0f, overshoot),
                    sweepDegrees = (state.degreeRange.endInclusive - state.degreeRange.start) + abs(overshoot),
                    radius = state.radius - 16.dp.toPx(),
                    currentDegree = state.degree + maxOf(0f, overshoot),
                    center = Offset(center.x, size.height),
                ) { data ->
                    val tip = if (data.inActiveRange) colors.activeTickTipColor else colors.inactiveTickColor
                    val middle = if (data.inActiveRange) colors.activeTickColor else colors.inactiveTickColor.copy(alpha = 0.6f)
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(tip, middle, tip),
                            startY = tickHalf,
                            endY = -tickHalf,
                        ),
                        start = Offset(0f, tickHalf),
                        end = Offset(0f, -tickHalf),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
    ) {
        BasicText(
            text = valueText(state),
            modifier = Modifier.align(Alignment.BottomCenter),
            style = TextStyle(
                color = colors.valueColor,
                fontSize = 32.sp,
                fontFamily = FontFamily.Monospace,
            ),
        )
    }
}
