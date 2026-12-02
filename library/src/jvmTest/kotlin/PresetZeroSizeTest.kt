package com.sinasamaki.chroma.dial

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test

@OptIn(ExperimentalComposeUiApi::class)
class PresetZeroSizeTest {

    private fun renderAtZero(content: @androidx.compose.runtime.Composable () -> Unit) {
        val scene = ImageComposeScene(width = 200, height = 200, density = Density(2f)) {
            Box(Modifier.size(0.dp)) { content() }
        }
        try {
            repeat(3) { scene.render(it * 16_000_000L) }
        } finally {
            scene.close()
        }
    }

    @Test
    fun temperatureDialAtZeroSize() = renderAtZero { TemperatureDial(label = "Room") }

    @Test
    fun materialDialAtZeroSize() = renderAtZero { MaterialDial() }

    @Test
    fun progressGaugeDialAtZeroSize() = renderAtZero { ProgressGaugeDial() }
}
