---
title: DialLayout
description: Control how the dial's radius and center are derived from the available space.
---

`DialLayout` decides how big the dial is and where its center sits inside the space it's given. Pass it to any `Dial` as `layout`, or read it back from [`DialState.layout`](/reference/dial-state/).

```kotlin collapse={1-10}
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialLayout

@Composable
fun HeightDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp, 110.dp),
        startDegrees = 270f,
        sweepDegrees = 180f,
        layout = DialLayout.height(),
    )
}
```

## Definition

```kotlin
data class DialLayout(
    val radiusMode: RadiusMode = RadiusMode.WIDTH,
    val radiusFraction: Float = 0.5f,
    val center: Offset = Offset(0.5f, 0.5f),
)
```

| Parameter | Default | Description |
|-----------|---------|-------------|
| `radiusMode` | `RadiusMode.WIDTH` | Which side the radius is measured against. See [RadiusMode](/reference/radius-mode/) |
| `radiusFraction` | `0.5f` | Radius as a fraction of that side. `0.5` reaches the edges; less leaves room for ticks or labels |
| `center` | `Offset(0.5f, 0.5f)` | Center of the dial as a fraction of `(width, height)`. `(0.5, 0.5)` is the middle; `(0.5, 1.0)` sits on the bottom edge |

The radius in pixels is `radiusFraction × width` (or height), and you can read it as [`DialState.radius`](/reference/dial-state/). The center in pixels is `DialState.center`.

## Factory helpers

Two shortcuts cover most cases:

```kotlin
DialLayout.width(fraction = 0.5f, center = Offset(0.5f, 0.5f))   // radius from width
DialLayout.height(fraction = 0.5f, center = Offset(0.5f, 0.5f))  // radius from height
```

## Recipes

### Full circle (default)

In a square box the default layout already gives a centered circle that fills it.

```kotlin collapse={1-10}
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialLayout

@Composable
fun CircleDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
        layout = DialLayout(),   // the default
    )
}
```

### Horizontal semi-circle

For a half circle in a wide, short box, measure the radius from the height. Measured from the width, the arc would spill out of the box.

```kotlin collapse={1-10}
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialLayout

@Composable
fun SemiCircleLayoutDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp, 100.dp),
        startDegrees = 270f,
        sweepDegrees = 180f,
        layout = DialLayout.height(),
    )
}
```

### Bottom-anchored gauge

To sit a gauge on the bottom edge, move the center onto that edge and let the radius fill the whole height, with `radiusFraction = 1f`:

<div class="live-demo live-visual half">
  <video data-src="/layout_gauge.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="layout-gauge" data-fixed-size></div></div>
</div>

```kotlin collapse={1-12}
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialLayout
import com.sinasamaki.chroma.dial.RadiusMode

@Composable
fun BottomGaugeDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(220.dp, 120.dp),
        startDegrees = 270f,
        sweepDegrees = 180f,
        layout = DialLayout(
            radiusMode = RadiusMode.HEIGHT,
            radiusFraction = 1f,
            center = Offset(0.5f, 1f),   // center on the bottom edge
        ),
    )
}
```

### Leaving room for ticks or labels

When you draw ticks or text outside the track, shrink the radius so they don't get cut off at the edges:

```kotlin collapse={1-10}
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialLayout

@Composable
fun InsetDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
        layout = DialLayout.width(fraction = 0.4f),   // arc occupies the inner 80% of the box
    )
}
```

## See also

- [RadiusMode](/reference/radius-mode/), the `WIDTH` and `HEIGHT` options for `radiusMode`
- [Common Patterns](/components/common-patterns/), with these layouts in context
