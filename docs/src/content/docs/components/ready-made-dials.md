---
title: Ready-made dials
description: Finished dial designs you can drop in with one line.
---

ChromaDial ships three finished dials: a Material 3 slider bent into an arc, a gauge of ticks, and a glowing glass tube. Their shape and style are fixed, so you only pick the range, snapping, colors and what happens on change.

They all take a `DialState`, so you read the value the same way as any other dial:

```kotlin
val state = rememberDialState()

TubeDial(state = state, label = "Volume")

Text("Volume ${state.mappedValue.roundToInt()}")
```

Every ready-made dial also accepts `modifier`, `valueRange`, `interval`, `enabled`, [`fling`](/components/fling/), `onDegreeChange`, `onDegreeChangeFinished` and `interactionSource`. Each has a default size that a size on `modifier` overrides.

## MaterialDial

A Material 3 slider bent into an arc: a thick track split around a pill-shaped thumb, with a stop dot at the end. The thumb folds away when the dial is full.

<div class="live-demo live-visual">
  <video data-src="/preset_material.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="preset-material" data-fixed-size></div></div>
</div>

```kotlin
MaterialDial(
    state = state,
    colors = MaterialDialColors.default(
        activeTrackColor = Blue500,
        inactiveTrackColor = Blue500.copy(alpha = 0.2f),
    ),
)
```

| Color | Default | Controls |
|-------|---------|----------|
| `activeTrackColor` | `Violet500` | Track from the start to the thumb |
| `inactiveTrackColor` | `Violet500` at 20% | Track after the thumb |
| `thumbColor` | `Lime400` | The pill thumb |
| `stopIndicatorColor` | `Lime300` | The dot at the end of the track |

The arc sweeps 275° from the bottom. Default size 200dp.

## ProgressGaugeDial

A semicircle of ticks that light up as the thumb passes, with the value printed under the arc.

<div class="live-demo live-visual">
  <video data-src="/preset_progress_gauge.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="preset-progress-gauge" data-fixed-size></div></div>
</div>

```kotlin
ProgressGaugeDial(
    state = state,
    valueRange = 0f..10f,
    valueText = { "${(it.mappedValue * 10).roundToInt() / 10f}" },
)
```

`valueText` decides what's printed. By default it's the percentage, 0 to 100.

| Color | Default | Controls |
|-------|---------|----------|
| `activeTickColor` | `Green500` | Middle of each lit tick |
| `activeTickTipColor` | `Yellow200` | Both ends of each lit tick |
| `inactiveTickColor` | `Zinc700` | Unlit ticks |
| `thumbColor` | `Zinc950` | Top of the thumb gradient |
| `thumbGlowColor` | `Green950` | Bottom of the thumb gradient |
| `thumbBorderColor` | `Green400` | Thumb border |
| `valueColor` | `Green400` | The value text |

The arc runs 180° from left to right, anchored at the bottom edge. Default size 200 × 100dp.

## TubeDial

A glass tube that fills as the dial turns, with a glow that blends through your colors along the way, and the value and an optional label in the middle. Use it for volume, brightness, speed, a thermostat or any other level.

<div class="live-demo live-visual">
  <video data-src="/preset_tube.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="preset-tube" data-fixed-size></div></div>
</div>

```kotlin
TubeDial(
    state = state,
    label = "Volume",
)
```

`valueRange` defaults to `0f..100f` and `valueText` to the rounded value with no unit. Leave `label` out to hide the pill. As a thermostat, pass a temperature range and a unit:

```kotlin
TubeDial(
    state = state,
    valueRange = 16f..28f,
    interval = 270f / 24,   // half-degree steps
    label = "Bedroom",
    valueText = { "${(it.mappedValue * 2).roundToInt() / 2f}°C" },  // 21.5°C
)
```

`glowColors` takes one or more colors. The first is the glow at the start of the range, the last at the end, and any others are spaced evenly between, with the glow blending smoothly from one to the next. One color gives a flat glow, two a simple ramp:

```kotlin
TubeDial(
    state = state,
    label = "Brightness",
    colors = TubeDialColors.default(
        glowColors = listOf(Cyan400, Violet500),
    ),
)
```

| Color | Default | Controls |
|-------|---------|----------|
| `glowColors` | `Lime500`, `Yellow400`, `Orange400`, `Red600` | Glow along the range, blended between the stops |
| `tubeColor` | `Blue500` | The glass tube |
| `tubeOutlineColor` | `Blue200` | The tube's outline |
| `thumbRingColor` | `White` | Ring around the thumb |
| `textColor` | `White` | Value and label text |

The arc sweeps 270° with the gap at the bottom. Default size 230dp.
