package com.sinasamaki.chroma.dial.web

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import kotlin.math.abs
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.delay
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialFling
import com.sinasamaki.chroma.dial.DialLayout
import com.sinasamaki.chroma.dial.DialState
import com.sinasamaki.chroma.dial.RadiusMode
import com.sinasamaki.chroma.dial.MaterialDial
import com.sinasamaki.chroma.dial.MaterialDialColors
import com.sinasamaki.chroma.dial.ProgressGaugeDial
import com.sinasamaki.chroma.dial.TubeDial
import com.sinasamaki.chroma.dial.TubeDialColors
import com.sinasamaki.chroma.dial.rememberDialState
import kotlinx.coroutines.launch
import org.w3c.dom.HTMLElement
import kotlin.math.roundToInt

// The banner at the top of every docs page: a row of live dials about that page's topic, under the
// transparent header. The page passes its id as data-topic (see PageFrame.astro).

/** Room left at the top for the header that floats over the banner. */
private val HeaderRoom = 64.dp
private val BannerBottom = 24.dp
private val BannerGap = 40.dp
private val BannerEdge = 32.dp
/** Below this a dial reads as clutter: drop pieces instead of shrinking further. */
private val MinDial = 200.dp

/** One dial in a banner row. It gets a square [side] and owns its dial's state. */
private typealias BannerItem = @Composable (host: HTMLElement, side: Dp, seed: Int) -> Unit

/**
 * A piece of a banner row: a dial, a dial with a [card] beside it, or a card on its own. Dials take
 * whatever size the row allows; cards keep their width. [content] gets the dial size and whether
 * there's room to show the card.
 */
private class Slot(
    val card: Dp = 0.dp,
    val hasDial: Boolean = true,
    val content: @Composable (host: HTMLElement, side: Dp, seed: Int, showCard: Boolean) -> Unit,
)

private fun one(item: BannerItem) = Slot { host, side, seed, _ -> item(host, side, seed) }

/** Width of a code or log card next to its dial. */
private val CardWidth = 460.dp

@Composable
fun BannerVisual(host: HTMLElement) {
    val topic = host.getAttribute("data-topic") ?: ""
    Stage(host) { size ->
        val height = size.height - HeaderRoom - BannerBottom
        Box(Modifier.size(size.width, size.height).padding(top = HeaderRoom, bottom = BannerBottom), contentAlignment = Alignment.Center) {
            when (topic) {
                "components/state-based-api" -> SharedStateRow(host, size.width, height)
                else -> BannerRow(host, bannerItems(topic), size.width, height)
            }
        }
    }
}

/**
 * The topic's pieces, dials as big as the width and height allow. If that would make them too small,
 * pieces drop from alternating ends (the strongest sit in the middle); a lone dial-and-card piece
 * that still doesn't fit shows just its dial.
 */
@Composable
private fun BannerRow(host: HTMLElement, slots: List<Slot>, width: Dp, height: Dp) {
    fun dialSize(pieces: List<Slot>, cards: Boolean): Dp {
        val dials = pieces.count { it.hasDial }
        val shown = pieces.filter { !it.hasDial || cards }
        val cardWidth = shown.fold(0.dp) { sum, slot -> sum + slot.card }
        val count = dials + shown.count { it.card > 0.dp && it.hasDial } + pieces.count { !it.hasDial }
        val free = width - BannerEdge * 2 - cardWidth - BannerGap * (count - 1)
        return if (dials == 0) height else minOf(height, free / dials)
    }
    var start = 0
    var end = slots.size
    var fromEnd = true
    while (end - start > 1 && dialSize(slots.subList(start, end), true) < MinDial) {
        if (fromEnd) end-- else start++
        fromEnd = !fromEnd
    }
    // When only one piece fits, it should be a dial, not a lone card.
    if (end - start == 1 && !slots[start].hasDial) slots.indexOfFirst { it.hasDial }.takeIf { it >= 0 }?.let { start = it; end = it + 1 }
    val pieces = slots.subList(start, end)
    val showCards = dialSize(pieces, true) >= MinDial || pieces.size > 1
    val side = if (showCards) dialSize(pieces, true) else minOf(height, width - BannerEdge * 2)
    Row(horizontalArrangement = Arrangement.spacedBy(BannerGap), verticalAlignment = Alignment.CenterVertically) {
        pieces.forEachIndexed { i, slot -> slot.content(host, side, start + i, showCards) }
    }
}

// ─── Building blocks ─────────────────────────────────────────────────────────

/** State and idle motion for one banner dial, offset by [seed] so the row doesn't move in lockstep. */
@Composable
private fun banner(host: HTMLElement, seed: Int, sweep: Float, targets: List<Float> = DefaultTargets): Pair<DialState, MutableInteractionSource> {
    val order = targets.drop(seed % targets.size) + targets.take(seed % targets.size)
    val state = rememberDialState(initialDegree = sweep * order.last())
    val source = remember { MutableInteractionSource() }
    IdleMotion(host, state, source, sweep, order, period = 2100L + seed * 330)
    return state to source
}

private fun colored(tint: Int, interval: Float = 20f): BannerItem = { host, side, seed ->
    ColoredDial(host, side, Tints[tint % Tints.size], seed, interval)
}

private fun thick(color: Color, start: Float = 225f, sweep: Float = 270f): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, sweep)
    ThickArcDial(state, source, side, start, sweep, color, stroke = 14.dp)
}

private fun squash(color: Color): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 270f, listOf(1f, 0f, 0.6f, 0.3f))
    SquashDial(state, source, side, color)
}

private fun ticks(color: Color, interval: Float = 10f): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 360f)
    TickDial(state, source, side, color, interval)
}

private fun loopClock(color: Color, steps: Int = 12): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 360f, listOf(0.25f, 0.75f, 0.5f, 0f))
    LoopClock(state, source, side, color, steps)
}

private fun multiRing(tint: Int, turns: Int = 2): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 360f * turns, listOf(0.85f, 0.2f, 0.65f, 0.4f))
    Dial(state = state, modifier = Modifier.size(side * 0.78f), startDegrees = 225f, sweepDegrees = 360f * turns, interactionSource = source, colors = Tints[tint])
}

private fun counterclockwise(tint: Int): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 270f)
    Dial(state = state, modifier = Modifier.size(side), startDegrees = 135f, sweepDegrees = 270f, clockwise = false, interactionSource = source, colors = Tints[tint])
}

private fun fullCircle(tint: Int, interval: Float = 0f): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 360f)
    Dial(state = state, modifier = Modifier.size(side), sweepDegrees = 360f, interval = interval, interactionSource = source, colors = Tints[tint])
}

private fun gradient(): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 180f)
    GradientArcDial(state, source, side, DialLayout(RadiusMode.HEIGHT, radiusFraction = 1f, center = androidx.compose.ui.geometry.Offset(0.5f, 1f)))
}

private fun gauge(tint: Int): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 180f)
    GaugeDial(state, source, side, side / 2, Tints[tint])
}

private fun semicircle(tint: Int): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 180f)
    Dial(
        state = state,
        modifier = Modifier.size(side, side / 2),
        startDegrees = 270f,
        sweepDegrees = 180f,
        layout = DialLayout.height(fraction = 1f, center = androidx.compose.ui.geometry.Offset(0.5f, 1f)),
        interactionSource = source,
        colors = Tints[tint],
    )
}

private fun input(): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 270f)
    InputDial(state, source, side)
}

private fun stepped(tint: Int, steps: Int): BannerItem = { host, side, seed ->
    var target by remember { mutableFloatStateOf(270f * DefaultTargets[seed % DefaultTargets.size]) }
    val animated = remember { Animatable(target) }
    val source = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()
    val stepSize = 270f / steps
    IdleMotion(host, source, 270f, DefaultTargets.drop(seed % 5) + DefaultTargets, period = 2100L + seed * 330) {
        target = (it / stepSize).roundToInt() * stepSize
        animated.animateTo(target, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
    }
    Dial(
        degree = animated.value,
        onDegreeChange = {
            target = it
            scope.launch { animated.animateTo(it, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)) }
        },
        modifier = Modifier.size(side),
        startDegrees = 225f,
        sweepDegrees = 270f,
        steps = steps,
        interactionSource = source,
        colors = Tints[tint],
    )
}

private fun flinger(tint: Int, turns: Float = 1.5f): BannerItem = { host, side, seed ->
    val sweep = 360f * turns
    val (state, source) = banner(host, seed, sweep, listOf(0.8f, 0.2f, 1f, 0f))
    Box(contentAlignment = Alignment.Center) {
        Dial(
            state = state,
            modifier = Modifier.size(if (turns > 1f) side * 0.82f else side),
            startDegrees = 225f,
            sweepDegrees = sweep,
            interval = 15f,
            overshootDecay = 0.38f,
            overshootAnimationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
            fling = DialFling.Default,
            interactionSource = source,
            colors = Tints[tint],
        )
        BigNumber("${state.degree.toInt()}°", if (state.isFlinging) Lime400 else Zinc500, size = 26)
    }
}

private fun overshoot(tint: Int, decay: Float): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 270f, listOf(1f, 0f, 0.5f))
    Box(contentAlignment = Alignment.Center) {
        Dial(
            state = state,
            modifier = Modifier.size(side),
            startDegrees = 225f,
            sweepDegrees = 270f,
            overshootDecay = decay,
            overshootAnimationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
            interactionSource = source,
            colors = Tints[tint],
        )
        Caption("decay $decay")
    }
}

private val material: BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 275f)
    MaterialDial(state = state, modifier = Modifier.size(side), fling = DialFling.Default, interactionSource = source)
}

private fun materialTinted(active: Color): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 275f)
    MaterialDial(
        state = state,
        modifier = Modifier.size(side),
        fling = DialFling.Default,
        interactionSource = source,
        colors = MaterialDialColors.default(activeTrackColor = active, inactiveTrackColor = active.copy(alpha = 0.2f)),
    )
}

private val progressGauge: BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 180f)
    ProgressGaugeDial(state = state, modifier = Modifier.size(side, side / 2), fling = DialFling.Default, interactionSource = source)
}

private fun tube(label: String): BannerItem = { host, side, seed ->
    val (state, source) = banner(host, seed, 270f)
    TubeDial(state = state, modifier = Modifier.size(side), fling = DialFling.Default, interactionSource = source, label = label)
}

// ─── Code and log cards ──────────────────────────────────────────────────────

/** A dial with a code card beside it. [code] reads the dial's state, so live values stay current. */
private fun withCode(
    sweep: Float,
    targets: List<Float> = DefaultTargets,
    code: (DialState) -> List<String>,
    dial: @Composable (DialState, MutableInteractionSource, Dp) -> Unit,
) = Slot(card = CardWidth) { host, side, seed, showCard ->
    val (state, source) = banner(host, seed, sweep, targets)
    Row(horizontalArrangement = Arrangement.spacedBy(BannerGap), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(side), contentAlignment = Alignment.Center) { dial(state, source, side) }
        if (showCard) CodeCard(Modifier.width(CardWidth).heightIn(max = side), code(state))
    }
}

/** A code card on its own, [width] wide. */
private fun codeOnly(width: Dp, lines: List<String>) = Slot(card = width, hasDial = false) { _, side, _, _ ->
    CodeCard(Modifier.width(width).heightIn(max = side), lines)
}

/** A dial with a log of what happens to it: drags, hovers, value changes, flings, overshoot. */
private fun withLog(
    sweep: Float,
    title: String,
    targets: List<Float> = DefaultTargets,
    logOvershoot: Boolean = false,
    dial: @Composable (DialState, MutableInteractionSource, Dp) -> Unit,
) = Slot(card = CardWidth) { host, side, seed, showCard ->
    val (state, source) = banner(host, seed, sweep, targets)
    val log = rememberDialLog(state, source, logOvershoot)
    Row(horizontalArrangement = Arrangement.spacedBy(BannerGap), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(side), contentAlignment = Alignment.Center) { dial(state, source, side) }
        if (showCard) LogCard(Modifier.size(CardWidth, side), log, visible = ((side.value - 64) / 25).toInt().coerceAtLeast(4), title = title)
    }
}

@Composable
private fun rememberDialLog(state: DialState, source: MutableInteractionSource, logOvershoot: Boolean): EventLog {
    val log = remember { EventLog() }
    LaunchedEffect(source) {
        // While dragging, the pointer keeps slipping on and off the moving thumb; those hover
        // events would bury the value changes, so they're left out until the drag ends.
        var dragging = false
        source.interactions.collect {
            when (it) {
                is DragInteraction.Start -> {
                    dragging = true
                    log.add("DragInteraction.Start")
                }
                is DragInteraction.Stop -> {
                    dragging = false
                    log.add("DragInteraction.Stop")
                    delay(50)
                    if (!state.isFlinging) log.add("onDegreeChangeFinished()")
                }
                is HoverInteraction.Enter -> if (!dragging) log.add("HoverInteraction.Enter")
                is HoverInteraction.Exit -> if (!dragging) log.add("HoverInteraction.Exit")
            }
        }
    }
    LaunchedEffect(state) {
        var last = state.degree
        snapshotFlow { state.degree }.collect {
            if (abs(it - last) >= 15f) {
                log.add("onDegreeChange(${it.roundToInt()}f)")
                last = it
            }
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.isFlinging }.drop(1).collect { flinging ->
            if (flinging) log.add("isFlinging = true") else {
                log.add("isFlinging = false  // ${state.degree.roundToInt()}°")
                log.add("onDegreeChangeFinished()")
            }
        }
    }
    if (logOvershoot) LaunchedEffect(state) {
        var last = 0f
        snapshotFlow { state.overshootDegrees }.collect {
            if (abs(it - last) >= 4f || (it == 0f && last != 0f)) {
                log.add("overshootDegrees = ${(it * 10).roundToInt() / 10f}")
                last = it
            }
        }
    }
    return log
}

private fun f(value: Float, decimals: Int = 1): String {
    var m = 1f
    repeat(decimals) { m *= 10 }
    val v = (value * m).roundToInt() / m
    return if (decimals == 0) v.roundToInt().toString() else v.toString()
}

private fun introCode() = withCode(275f, code = { s ->
    listOf(
        "Dial(",
        "    state = state,        // ${s.degree.roundToInt()}°",
        "    startDegrees = 225f,",
        "    sweepDegrees = 275f,",
        ")",
        "",
        "state.value  // ${f(s.value, 2)}",
    )
}) { state, source, side ->
    Dial(state = state, modifier = Modifier.size(side), startDegrees = 225f, sweepDegrees = 275f, interactionSource = source, colors = LimeColors)
}

private fun basicsCode() = withCode(270f, code = { s ->
    listOf(
        "Dial(",
        "    state = state,",
        "    startDegrees = 225f,",
        "    sweepDegrees = 270f,",
        "    steps = 6,",
        ")",
        "",
        "state.degree  // ${f(s.degree)}",
    )
}) { state, source, side ->
    Dial(state = state, modifier = Modifier.size(side), startDegrees = 225f, sweepDegrees = 270f, steps = 6, interactionSource = source, colors = Tints[1])
}

private val tubeCodeColors = TubeDialColors.default(glowColors = listOf(Cyan400, Violet500))

private fun tubeCode() = withCode(270f, code = { s ->
    listOf(
        "val glow = listOf(Cyan400, Violet500)",
        "",
        "TubeDial(",
        "    state = state,",
        "    label = \"Volume\",",
        "    colors = TubeDialColors.default(glow),",
        ")",
        "",
        "state.mappedValue  // ${f(s.mappedValue)}",
    )
}) { state, source, side ->
    TubeDial(state = state, modifier = Modifier.size(side), fling = DialFling.Default, interactionSource = source, colors = tubeCodeColors, label = "Volume")
}

private fun colorsCode() = withCode(270f, code = { _ ->
    listOf(
        "Dial(",
        "    state = state,",
        "    interval = 20f,",
        "    colors = DialColors.default(",
        "        activeTrackColor = Rose500,",
        "        thumbStrokeColor = Rose400,",
        "        activeTickColor = Rose300,",
        "    ),",
        ")",
    )
}) { state, source, side ->
    Dial(state = state, modifier = Modifier.size(side), startDegrees = 225f, sweepDegrees = 270f, interval = 20f, interactionSource = source, colors = Tints[2])
}

private fun ticksCode() = withCode(360f, code = { s ->
    listOf(
        "drawEveryInterval(",
        "    interval = 10f,",
        "    currentDegree = state.degree,",
        ") { data ->",
        "    drawLine(",
        "        if (data.inActiveRange) Blue400",
        "        else Zinc700, …",
        "    )",
        "}  // ${(s.degree / 10f).toInt() + 1} of 36 lit",
    )
}) { state, source, side -> TickDial(state, source, side, Blue400) }

private fun multiTurnCode() = withCode(360f * 3, listOf(0.85f, 0.2f, 0.65f, 0.4f), code = { s ->
    listOf(
        "Dial(",
        "    state = state,",
        "    sweepDegrees = 360f * 3,",
        "    interval = 30f,",
        ")",
        "",
        "state.degree  // ${s.degree.roundToInt()}°",
        "// turn ${(s.degree / 360f).toInt().coerceAtMost(2) + 1} of 3",
    )
}) { state, source, side ->
    // Finished turns grow outward as rings, so leave them room inside the slot.
    Dial(state = state, modifier = Modifier.size(side * 0.74f), startDegrees = 225f, sweepDegrees = 360f * 3, interval = 30f, interactionSource = source, colors = Tints[3])
}

private fun loopCode() = withCode(360f, listOf(0.25f, 0.75f, 0.5f, 0f), code = { s ->
    listOf(
        "Dial(",
        "    state = state,",
        "    sweepDegrees = 360f,",
        "    steps = 12,",
        "    loop = true,",
        ")",
        "",
        "state.degree  // ${f(s.degree)}",
    )
}) { state, source, side -> LoopClock(state, source, side, Lime400) }

private fun stateCode() = withCode(270f, code = { s ->
    listOf(
        "state.degree            // ${f(s.degree)}",
        "state.value             // ${f(s.value, 2)}",
        "state.mappedValue       // ${f(s.mappedValue)}",
        "state.absoluteDegree    // ${f(s.absoluteDegree % 360f)}",
        "state.overshootDegrees  // ${f(s.overshootDegrees)}",
        "state.isFlinging        // ${s.isFlinging}",
        "state.radius            // ${f(s.radius, 0)}",
    )
}) { state, source, side ->
    Dial(
        state = state,
        modifier = Modifier.size(side),
        startDegrees = 225f,
        sweepDegrees = 270f,
        valueRange = 16f..28f,
        fling = DialFling.Default,
        interactionSource = source,
        colors = Tints[1],
    )
}

private fun layoutCode() = withCode(180f, code = { _ ->
    listOf(
        "Dial(",
        "    state = state,",
        "    startDegrees = 270f,",
        "    sweepDegrees = 180f,",
        "    layout = DialLayout(",
        "        radiusMode = RadiusMode.HEIGHT,",
        "        radiusFraction = 1f,",
        "        center = Offset(0.5f, 1f),",
        "    ),",
        ")",
    )
}, dial = { state, source, side -> GaugeDial(state, source, side, side / 2, Tints[1]) })

private val installCode = codeOnly(
    600.dp,
    listOf(
        "// build.gradle.kts",
        "implementation(\"com.sinasamaki:chroma-dial:1.0.0-Alpha12\")",
        "",
        "import com.sinasamaki.chroma.dial.Dial",
        "import com.sinasamaki.chroma.dial.DialColors",
        "import com.sinasamaki.chroma.dial.DialLayout",
        "import com.sinasamaki.chroma.dial.rememberDialState",
    ),
)

private fun inputLog() = withLog(270f, title = "interactionSource") { state, source, side -> InputDial(state, source, side) }

private fun flingLog() = withLog(360f * 2, title = "fling", targets = listOf(0.8f, 0.2f, 1f, 0f)) { state, source, side ->
    Box(contentAlignment = Alignment.Center) {
        Dial(
            state = state,
            modifier = Modifier.size(side * 0.82f),
            startDegrees = 225f,
            sweepDegrees = 720f,
            interval = 15f,
            overshootDecay = 0.38f,
            overshootAnimationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
            fling = DialFling.Default,
            interactionSource = source,
            colors = Tints[0],
        )
        BigNumber("${state.degree.toInt()}°", if (state.isFlinging) Lime400 else Zinc500, size = 26)
    }
}

private fun overshootLog() = withLog(270f, title = "overshoot", targets = listOf(1f, 0f, 0.5f), logOvershoot = true) { state, source, side ->
    Box(contentAlignment = Alignment.Center) {
        Dial(
            state = state,
            modifier = Modifier.size(side),
            startDegrees = 225f,
            sweepDegrees = 270f,
            overshootDecay = 0.3f,
            overshootAnimationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
            interactionSource = source,
            colors = Tints[2],
        )
        Caption("decay 0.3")
    }
}

// ─── Topics ──────────────────────────────────────────────────────────────────

private fun bannerItems(topic: String): List<Slot> = when (topic) {
    "guides/introduction" -> listOf(introCode(), one(tube("Brightness")))
    "guides/installation" -> listOf(one(material), installCode, one(progressGauge))
    "components/dial-basics" -> listOf(basicsCode(), one(fullCircle(0)))
    "components/ready-made-dials" -> listOf(one(materialTinted(Blue500)), tubeCode(), one(progressGauge))
    "components/dial-colors", "reference/dial-colors" -> listOf(one(colored(1)), colorsCode(), one(colored(0)))
    "components/customization" -> listOf(ticksCode(), one(gradient()))
    "components/common-patterns" -> listOf(multiTurnCode(), one(gauge(2)))
    "components/overshoot" -> listOf(overshootLog(), one(overshoot(1, 0.8f)))
    "components/fling" -> listOf(flingLog(), one(flinger(2, 1.5f)))
    "components/loop" -> listOf(loopCode(), one(loopClock(Rose400, 6)))
    "components/responding-to-input" -> listOf(inputLog())
    "reference/dial-state" -> listOf(stateCode(), one(colored(2)))
    "reference/dial-layout", "reference/radius-mode" -> listOf(layoutCode(), one(semicircle(0)))
    else -> listOf(one(colored(1)), one(colored(0)), one(colored(2)))
}

/**
 * The State-based API banner: five dials sharing one degree. Turning any of them turns them all,
 * and each reads the same position through its own valueRange.
 */
@Composable
private fun SharedStateRow(host: HTMLElement, width: Dp, height: Dp) {
    var shared by remember { mutableFloatStateOf(120f) }
    val animated = remember { Animatable(shared) }
    val source = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()
    IdleMotion(host, source, 270f, DefaultTargets, period = 2400) {
        animated.animateTo(it, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessVeryLow))
    }
    val readings = listOf(
        Triple(16f..28f, "°C", 3),
        Triple(0f..100f, "%", 0),
        Triple(0f..11f, "", 2),
        Triple(0f..240f, "km/h", 1),
        Triple(-12f..12f, "dB", 4),
    )
    // The code card plus as many dials as fit at a good size; without the card on narrow screens.
    fun dialSize(dials: Int, card: Boolean): Dp {
        val pieces = dials + if (card) 1 else 0
        val free = width - BannerEdge * 2 - (if (card) CardWidth else 0.dp) - BannerGap * (pieces - 1)
        return minOf(height, free / dials)
    }
    val (fits, withCard) = (3 downTo 1).firstOrNull { dialSize(it, true) >= MinDial }?.let { it to true }
        ?: ((3 downTo 1).firstOrNull { dialSize(it, false) >= MinDial } ?: 1).let { it to false }
    val side = dialSize(fits, withCard)
    Row(horizontalArrangement = Arrangement.spacedBy(BannerGap), verticalAlignment = Alignment.CenterVertically) {
        if (withCard) {
            val degree = animated.value
            CodeCard(
                Modifier.size(CardWidth, side),
                listOf(
                    "val state = rememberDialState()",
                    "",
                    "Dial(state = state, …)",
                    "",
                    "state.degree       // ${f(degree)}",
                    "state.value        // ${f(degree / 270f, 2)}",
                    "state.mappedValue  // ${f(16f + degree / 270f * 12f)}",
                ),
            )
        }
        for ((range, unit, tint) in readings.take(fits)) {
            Box(contentAlignment = Alignment.Center) {
                Dial(
                    degree = animated.value,
                    onDegreeChange = { scope.launch { animated.snapTo(it) } },
                    modifier = Modifier.size(side),
                    startDegrees = 225f,
                    sweepDegrees = 270f,
                    valueRange = range,
                    interactionSource = source,
                    colors = Tints[tint],
                )
                val mapped = range.start + animated.value / 270f * (range.endInclusive - range.start)
                BigNumber("${mapped.roundToInt()}$unit", Zinc300, size = 26)
            }
        }
    }
}
