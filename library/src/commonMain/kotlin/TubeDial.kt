package com.sinasamaki.chroma.dial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Colors for [TubeDial]. The glow blends through [glowColors] as the dial turns: the first color
 * at the start of the range, the last at the end, and the others evenly spaced between.
 *
 * @param glowColors One or more glow colors. One gives a flat glow, two a simple ramp.
 * @param tubeColor The glass tube that fills as the dial turns.
 * @param tubeOutlineColor The tube's outline.
 * @param thumbRingColor The ring around the thumb.
 * @param textColor The value and label text.
 */
@Immutable
public data class TubeDialColors(
    val glowColors: List<Color>,
    val tubeColor: Color,
    val tubeOutlineColor: Color,
    val thumbRingColor: Color,
    val textColor: Color,
) {
    init {
        require(glowColors.isNotEmpty()) { "glowColors needs at least one color" }
    }

    public companion object {
        /** Lime to red glow inside a blue glass tube. */
        public fun default(
            glowColors: List<Color> = listOf(Lime500, Yellow400, Orange400, Red600),
            tubeColor: Color = Blue500,
            tubeOutlineColor: Color = Blue200,
            thumbRingColor: Color = White,
            textColor: Color = White,
        ): TubeDialColors = TubeDialColors(
            glowColors = glowColors,
            tubeColor = tubeColor,
            tubeOutlineColor = tubeOutlineColor,
            thumbRingColor = thumbRingColor,
            textColor = textColor,
        )
    }

    /** The glow at [value] (0..1), blended between the two nearest stops. */
    internal fun glowFor(value: Float): Color {
        if (glowColors.size == 1) return glowColors[0]
        val position = value.coerceIn(0f, 1f) * (glowColors.size - 1)
        val index = position.toInt().coerceAtMost(glowColors.size - 2)
        return lerp(glowColors[index], glowColors[index + 1], position - index)
    }
}

/**
 * A ready-made dial with a glowing glass tube that fills as it turns, a glow that blends through
 * [TubeDialColors.glowColors] along the way, and the value and an optional label in the middle.
 * Use it for volume, brightness, speed, a thermostat or any other level.
 *
 * The arc runs 270° with the gap at the bottom. Size it with [modifier]; it defaults to 230dp.
 *
 * @param state Holds the dial position. Read [DialState.mappedValue] for the value.
 * @param valueRange The range [DialState.mappedValue] maps to. Defaults to 0..100.
 * @param interval Snap interval in degrees, 0 for continuous.
 * @param fling Momentum after a quick release, or null for none. See [DialFling].
 * @param label Optional text in a pill under the value, such as "Volume" or a room name.
 * @param valueText The text in the middle. Defaults to the rounded value with no unit.
 */
@Composable
public fun TubeDial(
    state: DialState = rememberDialState(),
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
    interval: Float = 0f,
    enabled: Boolean = true,
    fling: DialFling? = null,
    onDegreeChange: ((Float) -> Unit)? = null,
    onDegreeChangeFinished: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    colors: TubeDialColors = TubeDialColors.default(),
    label: String? = null,
    valueText: (DialState) -> String = { "${it.mappedValue.roundToInt()}" },
) {
    Dial(
        state = state,
        modifier = modifier.size(230.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        interval = interval,
        valueRange = valueRange,
        enabled = enabled,
        fling = fling,
        onDegreeChange = onDegreeChange,
        onDegreeChangeFinished = onDegreeChangeFinished,
        interactionSource = interactionSource,
        thumb = { s -> TubeThumb(s, colors) },
        track = { s -> TubeTrack(s, colors, label, valueText) },
    )
}

@Composable
private fun TubeThumb(state: DialState, colors: TubeDialColors) {
    Box(
        Modifier
            .size(40.dp)
            .background(colors.thumbRingColor, CircleShape)
            .padding(6.dp)
            .background(colors.glowFor(state.value), CircleShape)
    )
}

/**
 * How far the glow layers reach past the dial. A blurred layer only renders inside its own bounds
 * (on the web it is cut off in a hard line), so the glows get this much room to fade out.
 */
private val GlowOverflow = 80.dp

/** Lays the content out [amount] bigger on every side, centered, without changing its own size. */
private fun Modifier.overflowBy(amount: Dp): Modifier = layout { measurable, constraints ->
    val extra = amount.roundToPx()
    val placeable = measurable.measure(
        Constraints.fixed(constraints.maxWidth + extra * 2, constraints.maxHeight + extra * 2)
    )
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-extra, -extra) }
}

@Composable
private fun TubeTrack(
    state: DialState,
    colors: TubeDialColors,
    label: String?,
    valueText: (DialState) -> String,
) {
    val glow = colors.glowFor(state.value)
    BoxWithConstraints {
        val density = LocalDensity.current
        val strokePx = with(density) { 20.dp.toPx() }
        val center = with(density) { Offset(maxWidth.toPx() / 2f, maxHeight.toPx() / 2f) }
        val overshoot = state.overshootDegrees
        val startAngle = state.startDegrees + minOf(0f, overshoot)
        val activeSweep = (state.degree - state.degreeRange.start).coerceAtLeast(1f) + abs(overshoot)
        val glowAngle = state.absoluteDegree - 90f + overshoot

        val path = remember(center, state.radius, strokePx, startAngle, activeSweep) {
            createTubePath(
                center = center,
                radius = state.radius - strokePx,
                startAngleDegrees = startAngle,
                sweepAngleDegrees = activeSweep,
                tubeRadius = strokePx / 2,
                density = density,
            )
        }
        val pathShape = remember(path) {
            object : Shape {
                override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
                    Outline.Generic(path)
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawPath(path, colors.tubeOutlineColor, style = Stroke(2.dp.toPx())) }
                .clip(pathShape)
                .blur(6.dp, BlurredEdgeTreatment.Unbounded)
                .drawBehind { drawPath(path, colors.tubeColor, style = Stroke(6.dp.toPx())) }
        )

        Box(
            Modifier
                .fillMaxSize()
                .overflowBy(GlowOverflow)
                .blur(40.dp, BlurredEdgeTreatment.Unbounded)
                .drawBehind {
                    val radians = glowAngle * PI.toFloat() / 180f
                    val r = state.radius - strokePx
                    drawCircle(
                        color = glow,
                        radius = 24.dp.toPx(),
                        center = Offset(this.center.x + r * cos(radians), this.center.y + r * sin(radians)),
                    )
                }
        )

        Box(
            Modifier
                .fillMaxSize()
                .overflowBy(GlowOverflow)
                .blur(60.dp, BlurredEdgeTreatment.Unbounded)
                .drawBehind {
                    val glowInset = strokePx + GlowOverflow.toPx()
                    if (size.minDimension > glowInset * 2) inset(glowInset) {
                        drawArc(
                            color = glow,
                            startAngle = glowAngle,
                            sweepAngle = -activeSweep * 0.4f,
                            useCenter = false,
                            style = Stroke(strokePx * 1.5f),
                        )
                    }
                }
        )

        Box(
            Modifier
                .fillMaxSize()
                .clip(pathShape)
                .blur(40.dp, BlurredEdgeTreatment.Unbounded)
                .drawBehind {
                    if (size.minDimension > strokePx * 2) inset(strokePx) {
                        drawArc(
                            color = glow,
                            startAngle = glowAngle,
                            sweepAngle = -activeSweep * 0.5f,
                            useCenter = false,
                            style = Stroke(strokePx * 1.5f),
                        )
                    }
                }
        )

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                text = valueText(state),
                style = TextStyle(color = colors.textColor, fontWeight = FontWeight.Bold, fontSize = 20.sp),
            )
            if (label != null) {
                Spacer(Modifier.height(12.dp))
                BasicText(
                    text = label,
                    modifier = Modifier
                        .background(
                            brush = Brush.verticalGradient(
                                listOf(colors.textColor.copy(alpha = 0f), colors.textColor.copy(alpha = 0.2f))
                            ),
                            shape = CircleShape,
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(colors.textColor, colors.textColor.copy(alpha = 0.1f))
                            ),
                            shape = CircleShape,
                        )
                        .padding(vertical = 4.dp, horizontal = 10.dp),
                    style = TextStyle(color = colors.textColor, fontSize = 12.sp),
                )
            }
        }
    }
}
