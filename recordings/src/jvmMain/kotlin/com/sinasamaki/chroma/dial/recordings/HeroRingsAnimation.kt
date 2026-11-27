package com.sinasamaki.chroma.dial.recordings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialLayout
import com.sinasamaki.chroma.dial.RadiusMode
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.sin

private val PageBackground = Color(0xFF0C0C0C)
private const val RING_COUNT = 5

@OptIn(ExperimentalComposeUiApi::class)
class HeroRingsAnimation : AnimationDefinition() {
    override val name = "hero_rings"
    override val durationMs = 12000L
    override val fps = 30
    override val width = 1920
    override val height = 800
    override val density = 1f

    private val cycles = listOf(1, 2, 1, 3, 2)
    private val phases = listOf(0.3f, 1.9f, 3.4f, 0.9f, 5.1f)
    private var progress by mutableFloatStateOf(0f)

    override fun onUpdate(scene: ImageComposeScene, frameIndex: Int, frameTimeMs: Long, progress: Float) {
        this.progress = frameIndex.toFloat() / frameCount
    }

    override val Content: @Composable () -> Unit = {
        BoxWithConstraints(Modifier.fillMaxSize().background(PageBackground)) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val thumbPx = with(LocalDensity.current) { 40.dp.toPx() }
            val outer = h - with(LocalDensity.current) { 12.dp.toPx() }
            val step = (outer - outer / 6f) / (RING_COUNT - 1)
            for (i in 0 until RING_COUNT) {
                val radius = outer - i * step
                val half = if (w / 2f >= radius) 90f else asin(w / 2f / radius) * 180f / PI.toFloat()
                val wave = sin(2f * PI.toFloat() * cycles[i] * progress + phases[i])
                Dial(
                    degree = half + wave * half * 0.8f,
                    onDegreeChange = {},
                    modifier = Modifier.fillMaxSize(),
                    startDegrees = 180f - half,
                    sweepDegrees = half * 2f,
                    enabled = false,
                    layout = DialLayout(RadiusMode.HEIGHT, (radius + thumbPx / 2f) / h, Offset(0.5f, 0f)),
                    thumb = {
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.size(16.dp).drawBehind {
                                    val r = size.minDimension / 2f
                                    drawCircle(Neutral950, r)
                                    drawCircle(Lime500, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                                }
                            )
                        }
                    },
                    track = { s ->
                        Box(
                            Modifier.fillMaxSize().drawBehind {
                                drawCircle(
                                    color = Lime500.copy(alpha = 0.1f),
                                    radius = s.radius - s.thumbSize / 2f,
                                    center = s.center,
                                    style = Stroke(1.5.dp.toPx()),
                                )
                            }
                        )
                    },
                )
            }
        }
    }
}
