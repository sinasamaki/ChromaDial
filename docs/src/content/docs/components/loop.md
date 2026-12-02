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

```kotlin
val state = rememberDialState()

Dial(
    state = state,
    sweepDegrees = 360f,
    steps = 12,
    fling = DialFling.Default,
    loop = true,
)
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

The default track fills its active arc from the start of the sweep up to the thumb. On a loop that means the fill jumps from full to empty when you cross the seam. Most looping dials look better without it. Give the active parts the same colors as the inactive ones (the default inactive track is `Zinc700`):

```kotlin
Dial(
    state = state,
    sweepDegrees = 360f,
    steps = 12,
    loop = true,
    colors = DialColors.default(
        activeTrackColor = Zinc700,
        activeTickColor = Zinc500,
        inactiveTickColor = Zinc500,
    ),
)
```

Or draw your own track with a [custom thumb and track](/components/customization/) that doesn't depend on how far along the dial is.

## Counting turns

`value` and `mappedValue` go from 0 to 1 and back to 0 every time the dial crosses the seam. If you need the total, count the crossings. A jump of more than half the sweep between two updates can only be a crossing:

```kotlin
var turns by remember { mutableIntStateOf(0) }
var last by remember { mutableFloatStateOf(state.degree) }

Dial(
    state = state,
    sweepDegrees = 360f,
    loop = true,
    onDegreeChange = { new ->
        if (new - last < -180f) turns++
        if (new - last > 180f) turns--
        last = new
    },
)

val total = turns * 360f + state.degree
```

If you only ever need the total, a multi-turn sweep without `loop` (see [Multi-Rotation](/components/common-patterns/#multi-rotation)) may be simpler, since it gives you a hard start and end.
