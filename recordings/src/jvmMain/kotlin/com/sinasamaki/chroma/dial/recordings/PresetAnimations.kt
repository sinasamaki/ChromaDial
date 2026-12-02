package com.sinasamaki.chroma.dial.recordings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import com.sinasamaki.chroma.dial.DialState
import com.sinasamaki.chroma.dial.MaterialDial
import com.sinasamaki.chroma.dial.ProgressGaugeDial
import com.sinasamaki.chroma.dial.TemperatureDial

@OptIn(ExperimentalComposeUiApi::class)
abstract class PresetAnimation(private val sweep: Float, private val from: Float = 0.1f) : AnimationDefinition() {
    override val durationMs = 5000L
    override val width = 600
    override val height = 600

    protected val state = DialState(initialDegree = sweep * from)

    override fun onUpdate(scene: ImageComposeScene, frameIndex: Int, frameTimeMs: Long, progress: Float) {
        val t = when {
            progress < 0.4f -> easeInOut(progress / 0.4f)
            progress < 0.55f -> 1f
            progress < 0.95f -> 1f - easeInOut((progress - 0.55f) / 0.4f)
            else -> 0f
        }
        state.degree = sweep * lerp(from, 1f, t)
    }

    @Composable
    protected fun Stage(content: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize().background(Neutral950), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

class PresetMaterialAnimation : PresetAnimation(sweep = 275f) {
    override val name = "preset_material"
    override val Content: @Composable () -> Unit = {
        Stage { MaterialDial(state = state, enabled = false) }
    }
}

class PresetProgressGaugeAnimation : PresetAnimation(sweep = 180f) {
    override val name = "preset_progress_gauge"
    override val Content: @Composable () -> Unit = {
        Stage { ProgressGaugeDial(state = state, enabled = false) }
    }
}

class PresetTemperatureAnimation : PresetAnimation(sweep = 270f, from = 0f) {
    override val name = "preset_temperature"
    override val Content: @Composable () -> Unit = {
        Stage { TemperatureDial(state = state, enabled = false, label = "Living room") }
    }
}
