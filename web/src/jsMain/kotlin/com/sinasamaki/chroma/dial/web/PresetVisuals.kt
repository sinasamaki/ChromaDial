package com.sinasamaki.chroma.dial.web

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.DialFling
import com.sinasamaki.chroma.dial.DialState
import com.sinasamaki.chroma.dial.MaterialDial
import com.sinasamaki.chroma.dial.ProgressGaugeDial
import com.sinasamaki.chroma.dial.TemperatureDial
import com.sinasamaki.chroma.dial.rememberDialState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import kotlin.time.TimeSource
import org.w3c.dom.HTMLElement

private val StageInset = 16.dp
private val DemoFractions = listOf(0.72f, 0.3f, 0.92f, 0.12f, 0.55f)

@Composable
fun PresetMaterialVisual(host: HTMLElement) {
    PresetStage(host, initialFraction = 0.4f, sweep = 275f) { state, interactionSource, side ->
        MaterialDial(
            state = state,
            modifier = Modifier.size(side),
            fling = DialFling.Default,
            interactionSource = interactionSource,
        )
    }
}

@Composable
fun PresetProgressGaugeVisual(host: HTMLElement) {
    PresetStage(host, initialFraction = 0.6f, sweep = 180f) { state, interactionSource, side ->
        ProgressGaugeDial(
            state = state,
            modifier = Modifier.size(side, side / 2),
            fling = DialFling.Default,
            interactionSource = interactionSource,
        )
    }
}

@Composable
fun PresetTemperatureVisual(host: HTMLElement) {
    PresetStage(host, initialFraction = 0.35f, sweep = 270f) { state, interactionSource, side ->
        TemperatureDial(
            state = state,
            modifier = Modifier.size(side),
            fling = DialFling.Default,
            interactionSource = interactionSource,
            label = "Living room",
        )
    }
}

@Composable
private fun PresetStage(
    host: HTMLElement,
    initialFraction: Float,
    sweep: Float,
    content: @Composable (DialState, MutableInteractionSource, Dp) -> Unit,
) {
    val background = rememberBackgroundBehind(host)
    val visible = rememberVisibleSize(host)
    val density = LocalDensity.current
    val state = rememberDialState(initialDegree = sweep * initialFraction)
    val interactionSource = remember { MutableInteractionSource() }
    DemoMotion(state, interactionSource, sweep)

    Box(Modifier.fillMaxSize().background(background))
    if (visible.width == 0 || visible.height == 0) return
    val width = with(density) { visible.width.toDp() }
    val height = with(density) { visible.height.toDp() }
    Box(Modifier.size(width, height), contentAlignment = Alignment.Center) {
        content(state, interactionSource, minOf(width, height) - StageInset * 2)
    }
}

@Composable
private fun DemoMotion(state: DialState, interactionSource: MutableInteractionSource, sweep: Float) {
    val hovered by interactionSource.collectIsHoveredAsState()
    val paused by rememberUpdatedState(hovered)
    var lastTouch by remember { mutableStateOf(TimeSource.Monotonic.markNow()) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { lastTouch = TimeSource.Monotonic.markNow() }
    }

    LaunchedEffect(state) {
        var step = 0
        delay(1200)
        while (true) {
            delay(2200)
            if (paused || state.isFlinging || lastTouch.elapsedNow().inWholeMilliseconds < 4000) continue
            try {
                state.animateTo(
                    targetDegree = sweep * DemoFractions[step % DemoFractions.size],
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessVeryLow,
                    ),
                )
            } catch (e: CancellationException) {
                coroutineContext.ensureActive()
            }
            step++
        }
    }
}
