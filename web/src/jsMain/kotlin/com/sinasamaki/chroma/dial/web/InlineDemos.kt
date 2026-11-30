package com.sinasamaki.chroma.dial.web

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialColors
import com.sinasamaki.chroma.dial.DialFling
import com.sinasamaki.chroma.dial.DialLayout
import com.sinasamaki.chroma.dial.DialState
import com.sinasamaki.chroma.dial.RadiusMode
import com.sinasamaki.chroma.dial.drawArc
import com.sinasamaki.chroma.dial.drawEveryInterval
import com.sinasamaki.chroma.dial.rememberDialState
import kotlinx.coroutines.launch
import org.w3c.dom.HTMLElement
import kotlin.math.absoluteValue

// Live versions of the docs' demo recordings. Each one is the code its section shows, moving on
// its own until someone grabs it. The recordings stay as the fallback (see the loader).

private val DemoInset = 28.dp
internal val DefaultTargets = listOf(0.72f, 0.3f, 0.92f, 0.12f, 0.55f)

internal val LimeColors = DialColors.default(
    activeTrackColor = Lime500,
    thumbStrokeColor = Lime400,
    activeTickColor = Lime300,
    inactiveTrackColor = Zinc700,
    inactiveTickColor = Zinc700,
)

/** A square demo: one dial with its own state and idle motion, sized to the visible area. */
@Composable
private fun DialDemo(
    host: HTMLElement,
    sweep: Float,
    initial: Float = 0.35f,
    targets: List<Float> = DefaultTargets,
    content: @Composable (state: DialState, source: MutableInteractionSource, side: Dp) -> Unit,
) {
    val state = rememberDialState(initialDegree = sweep * initial)
    val source = remember { MutableInteractionSource() }
    IdleMotion(host, state, source, sweep, targets)
    Stage(host) { size -> content(state, source, size.minDimension() - DemoInset * 2) }
}

/** A demo whose thumb glides between snap points: the degree passed in chases the snapped one. */
@Composable
private fun GlidingDemo(
    host: HTMLElement,
    sweep: Float,
    initial: Float = 0.35f,
    targets: List<Float> = DefaultTargets,
    content: @Composable (degree: Float, onDegreeChange: (Float) -> Unit, source: MutableInteractionSource, side: Dp) -> Unit,
) {
    var target by remember { mutableFloatStateOf(sweep * initial) }
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
    )
    val source = remember { MutableInteractionSource() }
    IdleMotion(host, source, sweep, targets) { target = it }
    Stage(host) { size -> content(animated, { target = it }, source, size.minDimension() - DemoInset * 2) }
}

@Composable
internal fun BigNumber(text: String, color: Color = Zinc300, size: Int = 40) {
    BasicText(
        text = text,
        style = TextStyle(color = color, fontSize = size.sp, fontWeight = FontWeight.Bold),
    )
}

@Composable
internal fun Caption(text: String, color: Color = Zinc400) {
    BasicText(text = text, style = TextStyle(color = color, fontSize = 13.sp, fontFamily = Mono))
}

// ─── Introduction ────────────────────────────────────────────────────────────

@Composable
fun IntroArcConfigDemo(host: HTMLElement) = DialDemo(host, sweep = 275f) { state, source, side ->
    ThickArcDial(state, source, side, startDegrees = 225f, sweepDegrees = 275f, color = Lime500)
}

/** A bold arc with a solid round thumb riding on it. */
@Composable
internal fun ThickArcDial(
    state: DialState,
    source: MutableInteractionSource,
    side: Dp,
    startDegrees: Float,
    sweepDegrees: Float,
    color: Color,
    stroke: Dp = 12.dp,
) {
    Dial(
        state = state,
        modifier = Modifier.size(side),
        startDegrees = startDegrees,
        sweepDegrees = sweepDegrees,
        interactionSource = source,
        thumb = { Box(Modifier.size(stroke * 2.4f).background(color, CircleShape)) },
        track = { s ->
            Box(Modifier.fillMaxSize().drawBehind {
                val thumb = stroke * 2.4f
                val outer = s.radius - (thumb / 2 - stroke / 2).toPx()
                drawArc(color.copy(alpha = 0.15f), s.startDegrees, s.sweepDegrees, outer, strokeWidth = stroke)
                drawArc(color, s.startDegrees, s.degree, outer, strokeWidth = stroke)
            })
        },
    )
}

@Composable
fun IntroMultiRingDemo(host: HTMLElement) = DialDemo(host, sweep = 720f, initial = 0.6f, targets = listOf(0.85f, 0.2f, 0.65f, 0.4f)) { state, source, side ->
    Dial(state = state, modifier = Modifier.size(side), startDegrees = 225f, sweepDegrees = 720f, interactionSource = source, colors = LimeColors)
}

// ─── Dial basics ─────────────────────────────────────────────────────────────

@Composable
fun BasicArcShapeDemo(host: HTMLElement) = DialDemo(host, sweep = 270f) { state, source, side ->
    Dial(state = state, modifier = Modifier.size(side), startDegrees = 225f, sweepDegrees = 270f, interactionSource = source, colors = LimeColors)
}

@Composable
fun BasicSnappingDemo(host: HTMLElement) = GlidingDemo(host, sweep = 270f, targets = listOf(4f / 6, 1f / 6, 1f, 2f / 6, 3f / 6)) { degree, onChange, source, side ->
    Dial(
        degree = degree,
        onDegreeChange = onChange,
        modifier = Modifier.size(side),
        startDegrees = 225f,
        sweepDegrees = 270f,
        steps = 6,
        interactionSource = source,
        colors = LimeColors,
    )
}

@Composable
fun BasicMappedValueDemo(host: HTMLElement) = DialDemo(host, sweep = 270f) { state, source, side ->
    Dial(
        state = state,
        modifier = Modifier.size(side),
        startDegrees = 225f,
        sweepDegrees = 270f,
        valueRange = 0f..100f,
        interactionSource = source,
        thumb = { Box(Modifier.size(26.dp).background(Lime500, CircleShape).border(2.dp, Lime300, CircleShape)) },
        track = { s ->
            Box(Modifier.fillMaxSize().drawBehind {
                val outer = s.radius - 9.dp.toPx()
                drawArc(Zinc700, s.startDegrees, s.sweepDegrees, outer, strokeWidth = 8.dp)
                drawArc(Lime500, s.startDegrees, s.degree, outer, strokeWidth = 8.dp)
            }, contentAlignment = Alignment.Center) {
                BigNumber("${s.mappedValue.toInt()}", Lime300, size = 48)
            }
        },
    )
}

@Composable
fun BasicCounterclockwiseDemo(host: HTMLElement) = DialDemo(host, sweep = 270f) { state, source, side ->
    Dial(state = state, modifier = Modifier.size(side), startDegrees = 135f, sweepDegrees = 270f, clockwise = false, interactionSource = source, colors = LimeColors)
}

// ─── Colors ──────────────────────────────────────────────────────────────────

internal fun tint(active: Color, stroke: Color, tick: Color) = DialColors.default(
    activeTrackColor = active,
    thumbStrokeColor = stroke,
    activeTickColor = tick,
    inactiveTrackColor = Zinc700,
    inactiveTickColor = Zinc700,
)

internal val Tints = listOf(
    LimeColors,
    tint(Blue500, Blue400, Blue300),
    tint(Rose500, Rose400, Rose300),
    tint(Violet500, Violet400, Fuchsia400),
    tint(Amber400, Amber300, Amber300),
    tint(Cyan400, Teal400, Emerald400),
)

/** A default dial with its own state, idle motion and colors: the building block of the rows. */
@Composable
internal fun ColoredDial(host: HTMLElement, side: Dp, colors: DialColors, seed: Int, interval: Float = 20f) {
    val state = rememberDialState(initialDegree = 270f * DefaultTargets[seed % DefaultTargets.size])
    val source = remember { MutableInteractionSource() }
    IdleMotion(host, state, source, 270f, DefaultTargets.drop(seed % DefaultTargets.size) + DefaultTargets, period = 2000L + seed * 270)
    Dial(state = state, modifier = Modifier.size(side), startDegrees = 225f, sweepDegrees = 270f, interval = interval, interactionSource = source, colors = colors)
}

@Composable
fun DialColorsDemo(host: HTMLElement) = Stage(host) { size ->
    val side = minOf(size.height - DemoInset * 2, (size.width - DemoInset * 4) / 3)
    Row(horizontalArrangement = Arrangement.spacedBy(DemoInset), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until 3) ColoredDial(host, side, Tints[i], seed = i)
    }
}

// ─── Custom thumb & track ────────────────────────────────────────────────────

@Composable
fun CustomInvisibleThumbDemo(host: HTMLElement) = DialDemo(host, sweep = 300f, initial = 0.6f) { state, source, side ->
    Dial(
        state = state,
        modifier = Modifier.size(side),
        startDegrees = 210f,
        sweepDegrees = 300f,
        interactionSource = source,
        thumb = { Box(Modifier.size(44.dp)) },
        track = { s ->
            Box(Modifier.fillMaxSize().drawBehind {
                drawArc(Zinc800, s.startDegrees, s.sweepDegrees, s.radius, strokeWidth = 40.dp)
                drawArc(Lime500, s.startDegrees, s.degree, s.radius, strokeWidth = 40.dp)
            }, contentAlignment = Alignment.Center) {
                BigNumber("${(s.value * 100).toInt()}%", Lime300)
            }
        },
    )
}

@Composable
fun CustomOvershootDemo(host: HTMLElement) = DialDemo(host, sweep = 270f, targets = listOf(1f, 0f, 0.6f)) { state, source, side ->
    SquashDial(state, source, side, Blue500)
}

/** A thumb that squashes as it's pulled past either end. */
@Composable
internal fun SquashDial(state: DialState, source: MutableInteractionSource, side: Dp, color: Color) {
    Dial(
        state = state,
        modifier = Modifier.size(side),
        startDegrees = 225f,
        sweepDegrees = 270f,
        overshootDecay = 0.3f,
        overshootAnimationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        interactionSource = source,
        thumb = { s ->
            val scale = 1f - (s.overshootDegrees.absoluteValue / 120f).coerceIn(0f, 0.4f)
            Box(Modifier.size(32.dp).graphicsLayer { scaleX = scale; scaleY = 2f - scale }.background(color, CircleShape))
        },
        track = { s ->
            Box(Modifier.fillMaxSize().drawBehind {
                val outer = s.radius - 12.dp.toPx()
                drawArc(Zinc700, s.startDegrees, s.sweepDegrees, outer, strokeWidth = 8.dp)
                drawArc(color, s.startDegrees + minOf(0f, s.overshootDegrees), s.degree + s.overshootDegrees.absoluteValue, outer, strokeWidth = 8.dp)
            })
        },
    )
}

@Composable
fun CustomTickMarksDemo(host: HTMLElement) = DialDemo(host, sweep = 360f) { state, source, side ->
    TickDial(state, source, side, Blue400)
}

/** Ticks drawn with drawEveryInterval, lit up to the thumb. */
@Composable
internal fun TickDial(state: DialState, source: MutableInteractionSource, side: Dp, color: Color, interval: Float = 10f) {
    Dial(
        state = state,
        modifier = Modifier.size(side),
        sweepDegrees = 360f,
        interactionSource = source,
        thumb = { Box(Modifier.size(18.dp).background(color, CircleShape)) },
        track = { s ->
            Box(Modifier.fillMaxSize().drawBehind {
                drawEveryInterval(
                    interval = interval,
                    startDegrees = s.startDegrees,
                    sweepDegrees = s.sweepDegrees,
                    center = s.center,
                    radius = s.radius - 22.dp.toPx(),
                    currentDegree = s.degree,
                ) { data ->
                    val long = data.index % 3 == 0
                    drawLine(
                        color = if (data.inActiveRange) color else Zinc700,
                        start = Offset.Zero,
                        end = Offset(0f, (if (long) 18.dp else 10.dp).toPx()),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }, contentAlignment = Alignment.Center) {
                BigNumber("${s.degree.toInt()}°", Zinc300, size = 32)
            }
        },
    )
}

@Composable
fun CustomGradientDemo(host: HTMLElement) {
    val state = rememberDialState(initialDegree = 70f)
    val source = remember { MutableInteractionSource() }
    IdleMotion(host, state, source, 180f, DefaultTargets)
    Stage(host) { size -> GradientArcDial(state, source, minOf(size.width - DemoInset * 2, (size.height - DemoInset) * 2)) }
}

/** The "complete example" from Custom Thumb & Track: a semicircle with a gradient fill. */
@Composable
internal fun GradientArcDial(state: DialState, source: MutableInteractionSource, width: Dp, layout: DialLayout = DialLayout.height()) {
    Dial(
        state = state,
        modifier = Modifier.size(width, width / 2),
        startDegrees = 270f,
        sweepDegrees = 180f,
        layout = layout,
        interactionSource = source,
        thumb = {
            Box(
                Modifier.size(24.dp)
                    .background(Brush.radialGradient(listOf(Color.White, Blue500)), CircleShape)
                    .border(2.dp, Color.White, CircleShape)
            )
        },
        track = { s ->
            Box(Modifier.fillMaxSize().drawBehind {
                val outer = s.radius - 4.dp.toPx()
                drawArc(Zinc800, s.startDegrees, s.sweepDegrees, outer, center = s.center, strokeWidth = 16.dp)
                // ChromaDial's brush drawArc always centers on the canvas, so draw this one around the
                // dial's own center (which a layout can move) with Compose's drawArc.
                val stroke = 16.dp.toPx()
                val r = outer - stroke / 2
                drawArc(
                    brush = Brush.sweepGradient(listOf(Cyan400, Blue500, Violet500, Cyan400), center = s.center),
                    startAngle = s.startDegrees - 90f,
                    sweepAngle = s.degree,
                    useCenter = false,
                    topLeft = Offset(s.center.x - r, s.center.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }, contentAlignment = Alignment.BottomCenter) {
                BigNumber("${(s.value * 100).toInt()}%", Zinc300, size = 28)
            }
        },
    )
}

// ─── State-based API ─────────────────────────────────────────────────────────

@Composable
fun BasicProgrammaticDemo(host: HTMLElement) {
    val state = rememberDialState(initialDegree = 90f)
    val source = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()
    IdleMotion(host, state, source, 360f, listOf(0.5f, 0f, 0.75f, 0.25f), period = 2600)
    Stage(host) { size ->
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Dial(state = state, modifier = Modifier.size(size.minDimension() - 96.dp), sweepDegrees = 360f, interactionSource = source, colors = LimeColors)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, target) in listOf("Reset" to 0f, "Halfway" to 180f, "¾" to 270f)) {
                    Chip(label) {
                        // Counts as a touch, so the idle motion leaves the dial where the button put it.
                        scope.launch { source.emit(PressInteraction.Press(Offset.Zero)) }
                        scope.launch { state.animateTo(target) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Chip(label: String, onClick: () -> Unit) {
    BasicText(
        text = label,
        modifier = Modifier
            .pointerHoverIcon(PointerIcon.Hand)
            .border(1.dp, Zinc700, CircleShape)
            .background(Zinc800.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        style = TextStyle(color = Zinc300, fontSize = 14.sp),
    )
}

// ─── Common patterns ─────────────────────────────────────────────────────────

@Composable
fun BasicFullCircleDemo(host: HTMLElement) = DialDemo(host, sweep = 360f) { state, source, side ->
    Dial(state = state, modifier = Modifier.size(side), sweepDegrees = 360f, interactionSource = source, colors = LimeColors)
}

@Composable
fun BasicSemiCircleDemo(host: HTMLElement) {
    val state = rememberDialState(initialDegree = 90f)
    val source = remember { MutableInteractionSource() }
    IdleMotion(host, state, source, 180f, DefaultTargets)
    Stage(host) { size ->
        val width = minOf(size.width - DemoInset * 2, (size.height - DemoInset) * 2)
        Dial(
            state = state,
            modifier = Modifier.size(width, width / 2),
            startDegrees = 270f,
            sweepDegrees = 180f,
            layout = DialLayout.height(),
            interactionSource = source,
            colors = LimeColors,
        )
    }
}

@Composable
fun BasicSteppedDemo(host: HTMLElement) = GlidingDemo(host, sweep = 220f, initial = 9f / 11, targets = listOf(0f, 6f / 11, 1f, 3f / 11, 8f / 11)) { degree, onChange, source, side ->
    Dial(
        degree = degree,
        onDegreeChange = onChange,
        modifier = Modifier.size(side),
        startDegrees = -90f,
        sweepDegrees = 220f,
        interval = 20f,
        interactionSource = source,
        colors = LimeColors,
    )
}

@Composable
fun BasicMultiRotationDemo(host: HTMLElement) = DialDemo(host, sweep = 1440f, initial = 0.6f, targets = listOf(0.9f, 0.15f, 0.55f, 0.3f)) { state, source, side ->
    Dial(state = state, modifier = Modifier.size(side), sweepDegrees = 1440f, interval = 6f, interactionSource = source, colors = LimeColors)
}

// ─── Overshoot, fling, loop ──────────────────────────────────────────────────

@Composable
fun StateOvershootDemo(host: HTMLElement) = DialDemo(host, sweep = 270f, targets = listOf(1f, 0f, 0.5f)) { state, source, side ->
    Dial(
        state = state,
        modifier = Modifier.size(side),
        startDegrees = 225f,
        sweepDegrees = 270f,
        overshootDecay = 0.3f,
        overshootAnimationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        interactionSource = source,
        colors = LimeColors,
    )
}

@Composable
fun FlingDemo(host: HTMLElement) = DialDemo(host, sweep = 540f, initial = 0.1f, targets = listOf(0.8f, 0.2f, 1f, 0f)) { state, source, side ->
    Box(contentAlignment = Alignment.Center) {
        Dial(
            state = state,
            modifier = Modifier.size(side),
            startDegrees = 225f,
            sweepDegrees = 540f,
            interval = 15f,
            overshootDecay = 0.38f,
            overshootAnimationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
            fling = DialFling.Default,
            interactionSource = source,
            colors = LimeColors,
        )
        BigNumber("${state.degree.toInt()}°", if (state.isFlinging) Lime400 else Zinc400, size = 30)
    }
}

@Composable
fun LoopDemo(host: HTMLElement) = DialDemo(host, sweep = 360f, initial = 0f, targets = listOf(0.25f, 0.75f, 0.5f, 0f)) { state, source, side ->
    LoopClock(state, source, side, Lime400)
}

/** A 12-step dial that wraps around, with no fill so the seam doesn't jump. */
@Composable
internal fun LoopClock(state: DialState, source: MutableInteractionSource, side: Dp, color: Color, steps: Int = 12) {
    Box(contentAlignment = Alignment.Center) {
        Dial(
            state = state,
            modifier = Modifier.size(side),
            sweepDegrees = 360f,
            steps = steps,
            fling = DialFling.Default,
            loop = true,
            interactionSource = source,
            colors = DialColors.default(activeTrackColor = Zinc700, inactiveTrackColor = Zinc700, thumbStrokeColor = color, activeTickColor = Zinc500, inactiveTickColor = Zinc500),
        )
        BigNumber("${(state.degree / (360f / steps)).toInt()}", Zinc300, size = 44)
    }
}

// ─── Responding to input ─────────────────────────────────────────────────────

@Composable
fun InputInteractionDemo(host: HTMLElement) = DialDemo(host, sweep = 270f) { state, source, side ->
    InputDial(state, source, side)
}

/** A dial that says what the pointer is doing, and lights up while it's held. */
@Composable
internal fun InputDial(state: DialState, source: MutableInteractionSource, side: Dp) {
    val dragging by source.collectIsDraggedAsState()
    val hovered by source.collectIsHoveredAsState()
    val accent by animateColorAsState(
        when {
            dragging -> Lime400
            hovered -> Amber300
            else -> Zinc500
        }
    )
    Box(contentAlignment = Alignment.Center) {
        Dial(
            state = state,
            modifier = Modifier.size(side),
            startDegrees = 225f,
            sweepDegrees = 270f,
            interactionSource = source,
            colors = tint(accent, accent, accent),
        )
        Caption(
            when {
                dragging -> "Dragging"
                hovered -> "Hovering"
                else -> "Idle"
            },
            accent,
        )
    }
}

// ─── DialLayout ──────────────────────────────────────────────────────────────

@Composable
fun LayoutGaugeDemo(host: HTMLElement) {
    val state = rememberDialState(initialDegree = 120f)
    val source = remember { MutableInteractionSource() }
    IdleMotion(host, state, source, 180f, DefaultTargets)
    Stage(host) { size ->
        val height = minOf(size.height - DemoInset, (size.width - DemoInset * 2) / 2)
        GaugeDial(state, source, height * 2, height, LimeColors)
    }
}

/** A semicircle sitting on its bottom edge: center on that edge, radius the whole height. */
@Composable
internal fun GaugeDial(state: DialState, source: MutableInteractionSource, width: Dp, height: Dp, colors: DialColors) {
    Box(Modifier.size(width, height).padding(top = 0.dp)) {
        Dial(
            state = state,
            modifier = Modifier.fillMaxSize(),
            startDegrees = 270f,
            sweepDegrees = 180f,
            interval = 15f,
            layout = DialLayout(RadiusMode.HEIGHT, radiusFraction = 1f, center = Offset(0.5f, 1f)),
            interactionSource = source,
            colors = colors,
        )
    }
}
