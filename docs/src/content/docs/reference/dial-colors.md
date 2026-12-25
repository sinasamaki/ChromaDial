---
title: DialColors
description: API reference for the DialColors class.
---

`DialColors` sets the colors of the default thumb and track. It only applies to the `Dial` overloads that take `colors`, not the ones with your own `thumb` and `track`.

```kotlin
@Immutable
data class DialColors(
    val inactiveTrackColor: Color,
    val activeTrackColor: Color,
    val thumbColor: Color,
    val thumbStrokeColor: Color,
    val inactiveTickColor: Color,
    val activeTickColor: Color,
)
```

## DialColors.default()

Build one with `default()` and override only what you need:

```kotlin
fun default(
    inactiveTrackColor: Color = Color(0xFF3F3F46),
    activeTrackColor: Color = Color(0xFF7CCF00),
    thumbColor: Color = Color(0xFF09090B),
    thumbStrokeColor: Color = Color(0xFF9AE600),
    inactiveTickColor: Color = Color(0xFF3F3F46),
    activeTickColor: Color = Color(0xFFBBF451),
): DialColors
```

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
fun CyanDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
        interval = 30f,
        colors = DialColors.default(
            activeTrackColor = Color(0xFF00B8DB),
            thumbStrokeColor = Color(0xFF00D3F2),
            activeTickColor = Color(0xFF53EAFD),
        ),
    )
}
```

## Properties

| Property | Default | Colors |
|----------|---------|--------|
| `inactiveTrackColor` | Zinc `0xFF3F3F46` | The background arc across the whole sweep |
| `activeTrackColor` | Lime `0xFF7CCF00` | The arc from the start to the thumb, including its stretch during an overshoot |
| `thumbColor` | Zinc `0xFF09090B` | The thumb's 16dp fill |
| `thumbStrokeColor` | Lime `0xFF9AE600` | The thumb's 4dp ring |
| `inactiveTickColor` | Zinc `0xFF3F3F46` | Ticks past the thumb |
| `activeTickColor` | Lime `0xFFBBF451` | Ticks up to the thumb |

Ticks are only drawn when the dial snaps, with `interval` or `steps`. On a multi-turn dial, every ring uses the same colors, fading as it moves outward.

What the default thumb and track look like, and when to replace them, is on [Default Dial Colors](/components/dial-colors/).
