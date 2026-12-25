---
title: Loop
description: Let a full-circle dial wrap around instead of stopping at the ends.
---

A dial normally has a start and an end, even a full 360° one. Drag past the end and the thumb stops and [overshoots](/components/overshoot/). With `loop` on there is no wall: turning past the end carries straight on from the start, in either direction, as many times as you like.

<div class="live-demo live-visual">
  <video data-src="/basics_loop.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-loop" data-fixed-size></div></div>
</div>

Loop is off by default. Turn it on with the `loop` parameter, which every `Dial` overload accepts:

```kotlin collapse={1-7}
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialFling
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun LoopingDial() {
    Dial(
        state = rememberDialState(),
        modifier = Modifier.size(200.dp),
        sweepDegrees = 360f,
        steps = 12,
        fling = DialFling.Default,
        loop = true,
    )
}
```

Use it when the start and end of the sweep sit in the same spot, like 360° or a whole number of turns. On a partial arc, like a 270° gauge, the thumb would jump across the gap.

## What changes

- `degree` stays between `0f` and `sweepDegrees`, and never equals `sweepDegrees`. Crossing the end brings it back to `0f`.
- There is no overshoot. `overshootDegrees` stays at `0f`.
- The start and end are the same snap point. With `steps = 12` on 360°, the 12 points are 0°, 30°, … 330°, and turning past 330° snaps to 0°.
- A [fling](/components/fling/) keeps spinning through the seam and slows down until it stops, without bouncing off an end.
- `animateTo` takes the shorter way around. From 350° to 20° it goes forward 30° across the seam, not back 330°.
- In controlled mode, a `degree` outside the range is wrapped into it instead of clamped, so passing `400f` on a 360° dial shows 40°.

## The active arc

The default track fills its active arc from the start of the sweep up to the thumb. On a loop that means the fill jumps from full to empty when you cross the seam. Most looping dials look better without it. Give the active parts the same colors as the inactive ones (the default inactive track is `0xFF3F3F46`):

```kotlin collapse={1-8}
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialColors
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun PlainLoopingDial() {
    Dial(
        state = rememberDialState(),
        modifier = Modifier.size(200.dp),
        sweepDegrees = 360f,
        steps = 12,
        loop = true,
        colors = DialColors.default(
            activeTrackColor = Color(0xFF3F3F46),   // same as the inactive track
            activeTickColor = Color(0xFF71717B),
            inactiveTickColor = Color(0xFF71717B),
        ),
    )
}
```

Or draw your own track with a [custom thumb and track](/components/customization/) that doesn't depend on how far along the dial is.

## Counting turns

`value` and `mappedValue` go from 0 to 1 and back to 0 every time the dial crosses the seam. If you need the total, count the crossings. A jump of more than half the sweep between two updates can only be a crossing:

```kotlin collapse={1-15}
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.rememberDialState
import kotlin.math.roundToInt

@Composable
fun TurnCountingDial() {
    val state = rememberDialState()
    var turns by remember { mutableIntStateOf(0) }
    var last by remember { mutableFloatStateOf(state.degree) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Dial(
            state = state,
            modifier = Modifier.size(200.dp),
            sweepDegrees = 360f,
            loop = true,
            onDegreeChange = { new ->
                if (new - last < -180f) turns++
                if (new - last > 180f) turns--
                last = new
            },
        )
        Text("${(turns * 360f + state.degree).roundToInt()}° in total")
    }
}
```

If you only ever need the total, a multi-turn sweep without `loop` (see [Multi-Rotation](/components/common-patterns/#multi-rotation)) may be simpler, since it gives you a hard start and end.
