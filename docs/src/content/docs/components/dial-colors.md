---
title: Default Dial Colors
description: Restyle the default thumb and track with DialColors.
---

The quickest way to restyle a `Dial` is `DialColors`. The default thumb and track stay, in your colors:

```kotlin collapse={1-11}
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialColors

@Composable
fun BlueDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
        interval = 20f,
        colors = DialColors.default(
            activeTrackColor = Color(0xFF2B7FFF),
            thumbStrokeColor = Color(0xFF51A2FF),
            activeTickColor = Color(0xFF8EC5FF),
        ),
    )
}
```

Leave `colors` out and you get the built-in lime on dark:

<div class="live-demo live-visual wide">
  <video data-src="/dial_colors.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="dial-colors" data-fixed-size></div></div>
</div>

## Colors

| Property | Default | Controls |
|----------|---------|----------|
| `inactiveTrackColor` | Zinc `0xFF3F3F46` | The background arc across the whole sweep |
| `activeTrackColor` | Lime `0xFF7CCF00` | The filled arc from the start to the thumb |
| `thumbColor` | Zinc `0xFF09090B` | Fill of the thumb |
| `thumbStrokeColor` | Lime `0xFF9AE600` | Ring around the thumb |
| `inactiveTickColor` | Zinc `0xFF3F3F46` | Ticks past the thumb |
| `activeTickColor` | Lime `0xFFBBF451` | Ticks up to the thumb |

Ticks only show up when the dial snaps, with `interval` or `steps`.

## The default thumb and track

The thumb is a 24dp circle: a 16dp fill inside a 4dp ring. The track is a 4dp arc with rounded caps, and it does a few things without being asked. It draws a tick at every snap point. When the user drags past either end, the active arc stretches with them (see [Overshoot](/components/overshoot/)). And when `sweepDegrees` goes past 360, each finished turn moves out into its own ring that grows and fades as the next one fills:

```kotlin collapse={1-9}
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial

@Composable
fun ThreeTurnDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
        sweepDegrees = 360f * 3,   // three full turns
        interval = 30f,
    )
}
```

For a different shape, not just different colors, replace the thumb and track with your own. See [Custom Thumb & Track](/components/customization/).
