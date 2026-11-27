package com.sinasamaki.chroma.dial.recordings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialFling
import com.sinasamaki.chroma.dial.DialState

@OptIn(ExperimentalComposeUiApi::class)
class FlingAnimation : AnimationDefinition() {
    override val name = "fling"
    override val durationMs = 7000L
    override val width = 400
    override val height = 400

    private val state = DialState(initialDegree = 30f)

    private data class Flick(val startFrame: Int, val frames: Int, val degrees: Double)

    private val flicks = listOf(
        Flick(startFrame = 30, frames = 8, degrees = 70.0),
        Flick(startFrame = 170, frames = 6, degrees = 110.0),
        Flick(startFrame = 300, frames = 6, degrees = -120.0),
    )

    private var pressAngle = 0.0

    override fun onUpdate(scene: ImageComposeScene, frameIndex: Int, frameTimeMs: Long, progress: Float) {
        val flick = flicks.firstOrNull { frameIndex in it.startFrame..(it.startFrame + it.frames) } ?: return
        val step = frameIndex - flick.startFrame
        if (step == 0) {
            pressAngle = state.absoluteDegree.toDouble()
            scene.sendPointerEventOnArc(PointerEventType.Press, pressAngle, frameTimeMs, radius = thumbRadius)
            return
        }
        val angle = pressAngle + flick.degrees * step / flick.frames
        val type = if (step == flick.frames) PointerEventType.Release else PointerEventType.Move
        scene.sendPointerEventOnArc(type, angle, frameTimeMs, radius = thumbRadius)
    }

    private val thumbRadius = 400 / 2f - 16f * 2f - 12f * 2f

    override val Content: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize().background(Neutral950).padding(16.dp), contentAlignment = Alignment.Center) {
            Dial(
                state = state,
                modifier = Modifier.fillMaxSize(),
                startDegrees = 225f,
                sweepDegrees = 270f * 2,
                interval = 15f,
                overshootDecay = 0.38f,
                overshootAnimationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                ),
                fling = DialFling.Default,
            )
            BasicText(
                text = "${state.degree.toInt()}°",
                style = TextStyle(
                    color = if (state.isFlinging) Lime400 else Zinc400,
                    fontSize = 28.sp,
                    fontFamily = FontFamily.Monospace,
                ),
            )
        }
    }
}
