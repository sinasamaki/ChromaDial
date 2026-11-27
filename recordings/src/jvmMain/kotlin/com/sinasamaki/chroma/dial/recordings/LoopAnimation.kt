package com.sinasamaki.chroma.dial.recordings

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
import com.sinasamaki.chroma.dial.DialColors
import com.sinasamaki.chroma.dial.DialFling
import com.sinasamaki.chroma.dial.DialState

// 12-step full circle with loop = true: drag clockwise past the top, drag back across it, then
// fling through the seam. The fling lands back on 0 so the video loops seamlessly.
@OptIn(ExperimentalComposeUiApi::class)
class LoopAnimation : AnimationDefinition() {
    override val name = "basics_loop"
    override val durationMs = 4600L
    override val width = 400
    override val height = 400

    private val state = DialState(initialDegree = 0f)

    private data class Move(val startFrame: Int, val frames: Int, val degrees: Double, val eased: Boolean)

    private val moves = listOf(
        Move(startFrame = 6, frames = 104, degrees = 450.0, eased = true),
        Move(startFrame = 112, frames = 76, degrees = -240.0, eased = true),
        Move(startFrame = 194, frames = 6, degrees = FLICK_DEGREES, eased = false),
    )

    private var pressAngle = 0.0

    override fun onUpdate(scene: ImageComposeScene, frameIndex: Int, frameTimeMs: Long, progress: Float) {
        val move = moves.firstOrNull { frameIndex in it.startFrame..(it.startFrame + it.frames) } ?: return
        val step = frameIndex - move.startFrame
        if (step == 0) {
            pressAngle = state.absoluteDegree.toDouble()
            scene.sendPointerEventOnArc(PointerEventType.Press, pressAngle, frameTimeMs, radius = thumbRadius)
            return
        }
        val linear = step.toFloat() / move.frames
        val t = if (move.eased) easeInOut(linear) else linear
        val angle = pressAngle + move.degrees * t
        val type = if (step == move.frames) PointerEventType.Release else PointerEventType.Move
        scene.sendPointerEventOnArc(type, angle, frameTimeMs, radius = thumbRadius)
    }

    private val thumbRadius = 400 / 2f - 16f * 2f - 12f * 2f

    override val Content: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize().background(Neutral950).padding(16.dp), contentAlignment = Alignment.Center) {
            Dial(
                state = state,
                modifier = Modifier.fillMaxSize(),
                sweepDegrees = 360f,
                steps = 12,
                fling = DialFling.Default,
                loop = true,
                // No active fill: on a loop it would jump from full to empty at the seam.
                colors = DialColors.default(
                    activeTrackColor = Zinc700,
                    inactiveTrackColor = Zinc700,
                    thumbStrokeColor = Lime400,
                    activeTickColor = Zinc500,
                    inactiveTickColor = Zinc500,
                ),
            )
            BasicText(
                text = "${(state.degree / 30f).toInt()}",
                style = TextStyle(
                    color = Zinc300,
                    fontSize = 56.sp,
                    fontFamily = FontFamily.Monospace,
                ),
            )
        }
    }

    private companion object {
        const val FLICK_DEGREES = 162.0
    }
}
