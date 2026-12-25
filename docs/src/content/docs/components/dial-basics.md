---
title: Dial Basics
description: Get started with the Dial component.
---

A `Dial` is a thumb that the user drags around an arc. You get back a degree, and what it controls is up to you.

## Your first Dial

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
fun FirstDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
    )
}
```

This is a controlled component: you own the state. The dial reports each new degree through `onDegreeChange`, and only moves once you store it.

## Shaping the arc

`startDegrees` is the screen angle where the dial starts. Read it like a clock: `0f` is 12 o'clock, `90f` is 3, `180f` is 6 and `270f` is 9. `sweepDegrees` is how far the user can turn from there. It defaults to a full `360f`, and can go past it for dials that turn several times.

<div class="live-demo live-visual">
  <video data-src="/basics_arc_shape.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-arc-shape" data-fixed-size></div></div>
</div>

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
fun ThreeQuarterDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,   // about 7:30
        sweepDegrees = 270f,   // three quarters of the way around
    )
}
```

## Snapping

Rotation is continuous by default. Give it `interval` or `steps` and it snaps:

<div class="live-demo live-visual">
  <video data-src="/basics_snapping.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-snapping" data-fixed-size></div></div>
</div>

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
fun SnappingDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
        interval = 15f,   // a stop every 15°
        // steps = 12,    // or split the sweep into 12 equal steps
    )
}
```

Use `steps` to split the sweep into equal parts, and `interval` when you care about the spacing. If you set both, `steps` wins. `steps = 12` gives 13 positions, since both ends count, or 12 on a [looping](/components/loop/) dial, where the ends are the same spot. The end of the sweep is always a stop, even when the interval doesn't divide it evenly.

## Reading the value

`degree` is how far the dial has turned from its start, from `0f` to `sweepDegrees`. It's not a screen angle: wherever `startDegrees` points, `degree` is `0f` there. Two readings on `DialState` are usually handier: `value` runs from `0f` to `1f` across the sweep, and `mappedValue` rescales it into a `valueRange` you pick.

<div class="live-demo live-visual">
  <video data-src="/basics_mapped_value.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-mapped-value" data-fixed-size></div></div>
</div>

The easiest way to use them is to hold the state yourself, with the [state-based API](/components/state-based-api/). `initialMappedValue` sets where it starts, in the same range:

```kotlin collapse={1-10}
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.rememberDialState
import kotlin.math.roundToInt

@Composable
fun PercentDial() {
    val state = rememberDialState(initialMappedValue = 40f)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Dial(
            state = state,
            modifier = Modifier.size(200.dp),
            sweepDegrees = 270f,
            valueRange = 0f..100f,
        )
        Text("${state.mappedValue.roundToInt()}%")
    }
}
```

When you show a whole number, use `roundToInt()` rather than `toInt()`. The value goes through degrees, so `3f` can come back as `2.9999998f`.

A custom `thumb` or `track` is handed the same `state`, so you can also draw the value right on the dial. See [Custom Thumb & Track](/components/customization/).

## Counterclockwise

Set `clockwise = false` and the thumb travels the other way. `degree`, `value` and `startDegrees` mean the same thing as before.

<div class="live-demo live-visual">
  <video data-src="/basics_counterclockwise.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-counterclockwise" data-fixed-size></div></div>
</div>

## Sizing and position

Always give the dial a size. Without one it shrinks to its thumb and draws outside its bounds. It's centered in that size, and its radius is half the width. Pass a `layout` to measure the radius against the height, shrink it to make room for labels, or move the center:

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
fun WideDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp, 110.dp),
        startDegrees = 270f,
        sweepDegrees = 180f,
        layout = DialLayout.height(),   // radius from the height, not the width
    )
}
```

[DialLayout](/reference/dial-layout/) has the details, including a gauge anchored to the bottom edge.

## Disabling the dial

`enabled = false` keeps the dial on screen but ignores drags, and drops the hand cursor on desktop.
