---
title: Ready-made dials
description: Finished dial designs you can drop in with one line.
---

ChromaDial ships three finished dials: a Material 3 slider bent into an arc, a gauge of ticks, and a glowing glass tube. Their shape and style are fixed, so you only pick the range, snapping, colors and what happens on change.

They all take a `DialState`, so you set and read the value the same way as any other dial:

```kotlin collapse={1-7}
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.sinasamaki.chroma.dial.TubeDial
import com.sinasamaki.chroma.dial.rememberDialState
import kotlin.math.roundToInt

@Composable
fun VolumeDial() {
    val state = rememberDialState(initialMappedValue = 40f)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TubeDial(state = state, label = "Volume")
        Text("Volume ${state.mappedValue.roundToInt()}")
    }
}
```

Every ready-made dial also accepts `modifier`, `valueRange`, `interval`, `enabled`, [`fling`](/components/fling/), `onDegreeChange`, `onDegreeChangeFinished` and `interactionSource`. Each has a default size that a size on `modifier` overrides. They don't take `steps`, so for a number of equal steps divide the sweep: `interval = 270f / 24`.

## MaterialDial

A Material 3 slider bent into an arc: a thick track split around a pill-shaped thumb, with a stop dot at the end. The thumb folds away when the dial is full.

<div class="live-demo live-visual">
  <video data-src="/preset_material.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="preset-material" data-fixed-size></div></div>
</div>

```kotlin collapse={1-5}
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.sinasamaki.chroma.dial.MaterialDial
import com.sinasamaki.chroma.dial.MaterialDialColors
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun BlueMaterialDial() {
    val state = rememberDialState()
    val blue = Color(0xFF2B7FFF)

    MaterialDial(
        state = state,
        colors = MaterialDialColors.default(
            activeTrackColor = blue,
            inactiveTrackColor = blue.copy(alpha = 0.2f),
        ),
    )
}
```

| Color | Default | Controls |
|-------|---------|----------|
| `activeTrackColor` | Violet `0xFF8E51FF` | Track from the start to the thumb |
| `inactiveTrackColor` | Violet `0xFF8E51FF` at 20% | Track after the thumb |
| `thumbColor` | Lime `0xFF9AE600` | The pill thumb |
| `stopIndicatorColor` | Lime `0xFFBBF451` | The dot at the end of the track |

The arc sweeps 275° from the bottom. Default size 200dp.

## ProgressGaugeDial

A semicircle of ticks that light up as the thumb passes, with the value printed under the arc.

<div class="live-demo live-visual">
  <video data-src="/preset_progress_gauge.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="preset-progress-gauge" data-fixed-size></div></div>
</div>

```kotlin collapse={1-4}
import androidx.compose.runtime.Composable
import com.sinasamaki.chroma.dial.ProgressGaugeDial
import com.sinasamaki.chroma.dial.rememberDialState
import kotlin.math.roundToInt

@Composable
fun ScoreGauge() {
    val state = rememberDialState(initialMappedValue = 7.5f)

    ProgressGaugeDial(
        state = state,
        valueRange = 0f..10f,
        valueText = { "${(it.mappedValue * 10).roundToInt() / 10f}" },
    )
}
```

`valueText` decides what's printed. By default it's the percentage, 0 to 100.

| Color | Default | Controls |
|-------|---------|----------|
| `activeTickColor` | Green `0xFF00C950` | Middle of each lit tick |
| `activeTickTipColor` | Yellow `0xFFFFF085` | Both ends of each lit tick |
| `inactiveTickColor` | Zinc `0xFF3F3F46` | Unlit ticks |
| `thumbColor` | Zinc `0xFF09090B` | Top of the thumb gradient |
| `thumbGlowColor` | Green `0xFF032E15` | Bottom of the thumb gradient |
| `thumbBorderColor` | Green `0xFF05DF72` | Thumb border |
| `valueColor` | Green `0xFF05DF72` | The value text |

The arc runs 180° from left to right, anchored at the bottom edge. Default size 200 × 100dp.

## TubeDial

A glass tube that fills as the dial turns, with a glow that blends through your colors along the way, and the value and an optional label in the middle. Use it for volume, brightness, speed, a thermostat or any other level.

<div class="live-demo live-visual">
  <video data-src="/preset_tube.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="preset-tube" data-fixed-size></div></div>
</div>

```kotlin collapse={1-3}
import androidx.compose.runtime.Composable
import com.sinasamaki.chroma.dial.TubeDial
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun SimpleTubeDial() {
    TubeDial(
        state = rememberDialState(initialMappedValue = 40f),
        label = "Volume",
    )
}
```

`valueRange` defaults to `0f..100f` and `valueText` to the rounded value with no unit. Leave `label` out to hide the pill. As a thermostat, pass a temperature range and a unit:

```kotlin collapse={1-4}
import androidx.compose.runtime.Composable
import com.sinasamaki.chroma.dial.TubeDial
import com.sinasamaki.chroma.dial.rememberDialState
import kotlin.math.roundToInt

@Composable
fun Thermostat() {
    val state = rememberDialState(initialMappedValue = 21.5f)

    TubeDial(
        state = state,
        valueRange = 16f..28f,
        interval = 270f / 24,   // the 270° sweep in 24 half-degree steps
        label = "Bedroom",
        valueText = { "${(it.mappedValue * 2).roundToInt() / 2f}°C" },  // 21.5°C
    )
}
```

`glowColors` takes one or more colors. The first is the glow at the start of the range, the last at the end, and any others are spaced evenly between, with the glow blending smoothly from one to the next. One color gives a flat glow, two a simple ramp:

```kotlin collapse={1-5}
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.sinasamaki.chroma.dial.TubeDial
import com.sinasamaki.chroma.dial.TubeDialColors
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun BrightnessDial() {
    TubeDial(
        state = rememberDialState(initialMappedValue = 60f),
        label = "Brightness",
        colors = TubeDialColors.default(
            glowColors = listOf(Color(0xFF00D3F2), Color(0xFF8E51FF)),
        ),
    )
}
```

| Color | Default | Controls |
|-------|---------|----------|
| `glowColors` | Lime `0xFF7CCF00`, Yellow `0xFFFDC700`, Orange `0xFFFF8904`, Red `0xFFE7000B` | Glow along the range, blended between the stops |
| `tubeColor` | Blue `0xFF2B7FFF` | The glass tube |
| `tubeOutlineColor` | Blue `0xFFBEDBFF` | The tube's outline |
| `thumbRingColor` | White `0xFFFFFFFF` | Ring around the thumb |
| `textColor` | White `0xFFFFFFFF` | Value and label text |

The arc sweeps 270° with the gap at the bottom. Default size 230dp.
