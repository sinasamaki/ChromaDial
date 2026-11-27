package com.sinasamaki.chroma.dial.web

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialFling
import com.sinasamaki.chroma.dial.DialLayout
import com.sinasamaki.chroma.dial.RadiusMode
import org.w3c.dom.HTMLElement
import kotlin.math.PI
import kotlin.math.asin
import kotlin.random.Random

private const val RING_COUNT = 5
private const val INPUT_QUIET_NANOS = 400_000_000L
private val ThumbTouchSize = 40.dp
private val ThumbClearance = 12.dp

@Composable
fun HeroVisual(host: HTMLElement) {
    val background = rememberBackgroundBehind(host)
    val visible = rememberVisibleSize(host)
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize().background(background))
    BoxWithConstraints(Modifier.size(with(density) { visible.width.toDp() }, with(density) { visible.height.toDp() })) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        if (width <= 0f || height <= 0f) return@BoxWithConstraints
        val outerRadius = height - with(density) { ThumbClearance.toPx() }
        val minRadius = outerRadius / 6f
        val step = (outerRadius - minRadius) / (RING_COUNT - 1)
        for (i in 0 until RING_COUNT) {
            HeroRing(
                index = i,
                radius = outerRadius - i * step,
                width = width,
                height = height,
            )
        }
    }
}

@Composable
private fun HeroRing(index: Int, radius: Float, width: Float, height: Float) {
    val density = LocalDensity.current
    val thumbPx = with(density) { ThumbTouchSize.toPx() }
    val visibleHalf = if (width / 2f >= radius) 90f else asin(width / 2f / radius) * 180f / PI.toFloat()
    val sweep = visibleHalf * 2f
    val random = remember(index) { Random(index * 7919 + 17) }
    var target by remember(index) {
        val angle = (random.nextFloat() * 2f - 1f) * visibleHalf
        mutableFloatStateOf(angle + visibleHalf)
    }
    val shown by animateFloatAsState(
        targetValue = target.coerceIn(0f, sweep),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    )
    var lastInput by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(0L) }
    val speed = remember(index) { 0.5f + random.nextFloat() * 0.3f }
    var direction by remember(index) { mutableFloatStateOf(if (random.nextBoolean()) 1f else -1f) }
    val interactionSource = remember { MutableInteractionSource() }
    val dragged by interactionSource.collectIsDraggedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val idle by rememberUpdatedState(!dragged && !hovered)
    val currentRadius by rememberUpdatedState(radius)
    val currentSweep by rememberUpdatedState(sweep)

    LaunchedEffect(index) {
        var last = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            val frames = ((frame - last) / 16_666_667f).coerceAtMost(4f)
            last = frame
            now = frame
            if (!idle || frame - lastInput < INPUT_QUIET_NANOS) continue
            val delta = speed / currentRadius * 180f / PI.toFloat() * frames * density.density
            var next = target.coerceIn(0f, currentSweep) + direction * delta
            if (next >= currentSweep) { next = currentSweep; direction = -1f }
            if (next <= 0f) { next = 0f; direction = 1f }
            target = next
        }
    }

    Dial(
        degree = shown,
        onDegreeChange = {
            if (it != shown.coerceIn(0f, sweep) || !idle) lastInput = now
            target = it
        },
        modifier = Modifier.fillMaxSize(),
        startDegrees = 180f - visibleHalf,
        sweepDegrees = sweep,
        layout = DialLayout(
            radiusMode = RadiusMode.HEIGHT,
            radiusFraction = (radius + thumbPx / 2f) / height,
            center = Offset(0.5f, 0f),
        ),
        overshootDecay = 0.4f,
        overshootAnimationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        fling = DialFling.friction(1.2f),
        interactionSource = interactionSource,
        thumb = { HeroThumb(active = dragged || hovered, pressed = dragged) },
        track = { s ->
            Box(
                Modifier.fillMaxSize().drawBehind {
                    drawCircle(
                        color = Lime500.copy(alpha = 0.1f),
                        radius = s.radius - s.thumbSize / 2f,
                        center = s.center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            )
        },
    )
}

@Composable
private fun HeroThumb(active: Boolean, pressed: Boolean) {
    val size by animateDpAsState(
        when {
            pressed -> 20.dp
            active -> 18.dp
            else -> 16.dp
        }
    )
    val stroke by animateDpAsState(
        when {
            pressed -> 3.dp
            active -> 2.5.dp
            else -> 2.dp
        }
    )
    val fill by animateColorAsState(if (active) Lime400 else Neutral950)
    Box(Modifier.size(ThumbTouchSize), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(size).drawBehind {
                val r = this.size.minDimension / 2f
                drawCircle(fill, radius = r)
                drawCircle(Lime500, radius = r - stroke.toPx() / 2f, style = Stroke(stroke.toPx()))
            }
        )
    }
}
