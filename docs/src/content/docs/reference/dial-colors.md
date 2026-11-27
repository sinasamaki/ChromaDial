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
    inactiveTrackColor: Color = Zinc700,
    activeTrackColor: Color = Lime500,
    thumbColor: Color = Zinc950,
    thumbStrokeColor: Color = Lime400,
    inactiveTickColor: Color = Zinc700,
    activeTickColor: Color = Lime300,
): DialColors
```

```kotlin
Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    interval = 30f,
    colors = DialColors.default(
        activeTrackColor = Cyan500,
        thumbStrokeColor = Cyan400,
        activeTickColor = Cyan300,
    ),
)
```

## Properties

| Property | Default | Colors |
|----------|---------|--------|
| `inactiveTrackColor` | `Zinc700` | The background arc across the whole sweep |
| `activeTrackColor` | `Lime500` | The arc from the start to the thumb, including its stretch during an overshoot |
| `thumbColor` | `Zinc950` | The thumb's 16dp fill |
| `thumbStrokeColor` | `Lime400` | The thumb's 4dp ring |
| `inactiveTickColor` | `Zinc700` | Ticks past the thumb |
| `activeTickColor` | `Lime300` | Ticks up to the thumb |

Ticks are only drawn when the dial snaps, with `interval` or `steps`. On a multi-turn dial, every ring uses the same colors, fading as it moves outward.

What the default thumb and track look like, and when to replace them, is on [Default Dial Colors](/components/dial-colors/).
