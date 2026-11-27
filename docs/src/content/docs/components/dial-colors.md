---
title: Default Dial Colors
description: Restyle the default thumb and track with DialColors.
---

The quickest way to restyle a `Dial` is `DialColors`. The default thumb and track stay, in your colors:

```kotlin
Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    interval = 20f,
    colors = DialColors.default(
        activeTrackColor = Blue500,
        thumbStrokeColor = Blue400,
        activeTickColor = Blue300,
    ),
)
```

Leave `colors` out and you get the built-in lime on dark:

<video src="/dial_colors.webm" class="wide" autoplay loop muted playsinline></video>

## Colors

| Property | Default | Controls |
|----------|---------|----------|
| `inactiveTrackColor` | `Zinc700` | The background arc across the whole sweep |
| `activeTrackColor` | `Lime500` | The filled arc from the start to the thumb |
| `thumbColor` | `Zinc950` | Fill of the thumb |
| `thumbStrokeColor` | `Lime400` | Ring around the thumb |
| `inactiveTickColor` | `Zinc700` | Ticks past the thumb |
| `activeTickColor` | `Lime300` | Ticks up to the thumb |

Ticks only show up when the dial snaps, with `interval` or `steps`.

## The default thumb and track

The thumb is a 24dp circle: a 16dp fill inside a 4dp ring. The track is a 4dp arc with rounded caps, and it does a few things without being asked. It draws a tick at every snap point. When the user drags past either end, the active arc stretches with them (see [Overshoot](/components/overshoot/)). And when `sweepDegrees` goes past 360, each finished turn moves out into its own ring that grows and fades as the next one fills:

```kotlin
Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    sweepDegrees = 360f * 3,   // three full turns
    interval = 30f,
)
```

For a different shape, not just different colors, replace the thumb and track with your own. See [Custom Thumb & Track](/components/customization/).
