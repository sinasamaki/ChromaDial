package com.sinasamaki.chroma.dial

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Colors for [MaterialDial].
 *
 * @param activeTrackColor The filled part of the track, from the start to the thumb.
 * @param inactiveTrackColor The rest of the track, after the thumb.
 * @param thumbColor The pill-shaped thumb.
 * @param stopIndicatorColor The dot that marks the end of the track.
 */
@Immutable
public data class MaterialDialColors(
    val activeTrackColor: Color,
    val inactiveTrackColor: Color,
    val thumbColor: Color,
    val stopIndicatorColor: Color,
) {
    public companion object {
        /** Violet track with a lime thumb. */
        public fun default(
            activeTrackColor: Color = Violet500,
            inactiveTrackColor: Color = Violet500.copy(alpha = 0.2f),
            thumbColor: Color = Lime400,
            stopIndicatorColor: Color = Lime300,
        ): MaterialDialColors = MaterialDialColors(
            activeTrackColor = activeTrackColor,
            inactiveTrackColor = inactiveTrackColor,
            thumbColor = thumbColor,
            stopIndicatorColor = stopIndicatorColor,
        )
    }
}

/**
 * A ready-made dial in the style of a Material 3 slider bent into an arc: a thick track split
 * around a pill-shaped thumb, with a stop indicator at the end. The thumb folds away when the
 * dial reaches its end.
 *
 * The arc runs 275° from the bottom. Size it with [modifier]; it defaults to 200dp.
 *
 * @param state Holds the dial position. Read [DialState.value] or [DialState.mappedValue].
 * @param valueRange The range [DialState.mappedValue] maps to.
 * @param interval Snap interval in degrees, 0 for continuous.
 * @param fling Momentum after a quick release, or null for none. See [DialFling].
 */
@Composable
public fun MaterialDial(
    state: DialState = rememberDialState(),
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    interval: Float = 0f,
    enabled: Boolean = true,
    fling: DialFling? = null,
    onDegreeChange: ((Float) -> Unit)? = null,
    onDegreeChangeFinished: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    colors: MaterialDialColors = MaterialDialColors.default(),
) {
    Dial(
        state = state,
        modifier = modifier.size(200.dp),
        startDegrees = 180f,
        sweepDegrees = 275f,
        interval = interval,
        valueRange = valueRange,
        enabled = enabled,
        fling = fling,
        onDegreeChange = onDegreeChange,
        onDegreeChangeFinished = onDegreeChangeFinished,
        interactionSource = interactionSource,
        thumb = { s -> MaterialDialThumb(s, colors) },
        track = { s -> MaterialDialTrack(s, colors) },
    )
}

@Composable
private fun MaterialDialThumb(state: DialState, colors: MaterialDialColors) {
    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        val showThumb by remember(state) {
            derivedStateOf { state.degree < state.degreeRange.endInclusive }
        }
        val scale by animateFloatAsState(if (showThumb) 1f else 0f)
        Box(
            Modifier
                .offset(y = (-16).dp)
                .width(6.dp)
                .height(40.dp)
                .graphicsLayer { scaleY = scale }
                .background(colors.thumbColor, CircleShape)
        )
    }
}

@Composable
private fun MaterialDialTrack(state: DialState, colors: MaterialDialColors) {
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val strokeWidth = 16.dp.toPx()
                val trackRadius = state.radius - strokeWidth / 2
                val overshoot = state.overshootDegrees
                val origin = state.startDegrees - 90f
                val startAngle = origin + minOf(0f, overshoot)
                val sweepRange = state.degreeRange.endInclusive - state.degreeRange.start
                val baseActiveSweep = (state.degree - state.degreeRange.start) - 10f
                val activeSweep = baseActiveSweep + abs(overshoot)
                val inactiveSweep = sweepRange - baseActiveSweep - 20f
                val arcTopLeft = Offset(center.x - trackRadius, center.y - trackRadius)
                val arcSize = Size(trackRadius * 2, trackRadius * 2)
                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)

                if (inactiveSweep > 0f) {
                    drawArc(
                        color = colors.inactiveTrackColor,
                        startAngle = origin + baseActiveSweep + 20f,
                        sweepAngle = inactiveSweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = stroke,
                    )
                }
                if (activeSweep > 0f) {
                    drawArc(
                        color = colors.activeTrackColor,
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = stroke,
                    )
                }

                val endRadians = (startAngle + sweepRange) * PI.toFloat() / 180f
                drawCircle(
                    color = colors.stopIndicatorColor,
                    radius = 4.dp.toPx(),
                    center = Offset(
                        center.x + trackRadius * cos(endRadians),
                        center.y + trackRadius * sin(endRadians),
                    ),
                )
            }
    )
}
