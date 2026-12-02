package com.sinasamaki.chroma.dial.web

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import com.sinasamaki.chroma.dial.DialState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import org.w3c.dom.HTMLElement
import kotlin.coroutines.coroutineContext
import kotlin.time.TimeSource

// Tailwind colors the visuals use. The library's palette is internal, so the ones we need live here.
internal val Zinc300 = Color(0xFFD4D4D8)
internal val Zinc400 = Color(0xFF9F9FA9)
internal val Zinc500 = Color(0xFF71717B)
internal val Zinc600 = Color(0xFF52525C)
internal val Zinc700 = Color(0xFF3F3F46)
internal val Zinc800 = Color(0xFF27272A)
internal val Zinc950 = Color(0xFF09090B)
internal val Lime200 = Color(0xFFD8F999)
internal val Sky400 = Color(0xFF00BCFF)
internal val Blue300 = Color(0xFF8EC5FF)
internal val Blue400 = Color(0xFF51A2FF)
internal val Blue500 = Color(0xFF2B7FFF)
internal val Cyan400 = Color(0xFF00D3F2)
internal val Violet400 = Color(0xFFA684FF)
internal val Violet500 = Color(0xFF8E51FF)
internal val Fuchsia400 = Color(0xFFED6AFF)
internal val Rose300 = Color(0xFFFFA1AD)
internal val Rose400 = Color(0xFFFF637E)
internal val Rose500 = Color(0xFFFF2056)
internal val Amber300 = Color(0xFFFFD230)
internal val Amber400 = Color(0xFFFFB900)
internal val Orange400 = Color(0xFFFF8904)
internal val Emerald400 = Color(0xFF00D492)
internal val Teal400 = Color(0xFF00D5BE)

/**
 * Fills the host with the page background behind it and lays [content] out at the size of the
 * visible area (the host itself is a fixed size and clipped; see `data-fixed-size`).
 */
@Composable
internal fun Stage(host: HTMLElement, content: @Composable (DpSize) -> Unit) {
    val background = rememberBackgroundBehind(host)
    val visible = rememberVisibleSize(host)
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize().background(background))
    if (visible.width == 0 || visible.height == 0) return
    val size = with(density) { DpSize(visible.width.toDp(), visible.height.toDp()) }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) { content(size) }
}

internal fun DpSize.minDimension(): Dp = if (width < height) width else height

/**
 * Moves a dial through [targets] (fractions of [sweep]) every couple of seconds, so a visual shows
 * what it does before anyone touches it. It waits while the dial is offscreen, hovered, dragged or
 * flung, and for a few seconds after the last touch.
 */
@Composable
internal fun IdleMotion(
    host: HTMLElement,
    state: DialState,
    interactionSource: MutableInteractionSource,
    sweep: Float,
    targets: List<Float>,
    period: Long = 2200,
) = IdleMotion(
    host = host,
    interactionSource = interactionSource,
    sweep = sweep,
    targets = targets,
    period = period,
    isBusy = { state.isFlinging },
) { target ->
    state.animateTo(
        targetDegree = target,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessVeryLow),
    )
}

/** [IdleMotion] for a dial whose degree you hold yourself: [animate] moves it to each target. */
@Composable
internal fun IdleMotion(
    host: HTMLElement,
    interactionSource: MutableInteractionSource,
    sweep: Float,
    targets: List<Float>,
    period: Long = 2200,
    isBusy: () -> Boolean = { false },
    animate: suspend (Float) -> Unit,
) {
    val onScreen by rememberUpdatedState(rememberOnScreen(host))
    val currentAnimate by rememberUpdatedState(animate)
    var lastTouch by remember { mutableStateOf(TimeSource.Monotonic.markNow()) }
    var dragging by remember { mutableStateOf(false) }
    var hovered by remember { mutableStateOf(false) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect {
            lastTouch = TimeSource.Monotonic.markNow()
            when (it) {
                is DragInteraction.Start -> dragging = true
                is DragInteraction.Stop, is DragInteraction.Cancel -> dragging = false
                is HoverInteraction.Enter -> hovered = true
                is HoverInteraction.Exit -> hovered = false
            }
        }
    }

    LaunchedEffect(interactionSource) {
        var step = 0
        delay(900 + period / 3)
        while (true) {
            delay(period)
            if (!onScreen || dragging || hovered || isBusy()) continue
            if (lastTouch.elapsedNow().inWholeMilliseconds < 4000) continue
            try {
                currentAnimate(sweep * targets[step % targets.size])
            } catch (e: CancellationException) {
                coroutineContext.ensureActive()
            }
            step++
        }
    }
}
