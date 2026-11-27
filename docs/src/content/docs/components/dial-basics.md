---
title: Dial Basics
description: Get started with the Dial component.
---

A `Dial` is a thumb that the user drags around an arc. You get back a degree, and what it controls is up to you.

## Your first Dial

```kotlin
var degree by remember { mutableFloatStateOf(0f) }

Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    modifier = Modifier.size(200.dp),
)
```

This is a controlled component: you own the state. The dial reports each new degree through `onDegreeChange`, and only moves once you store it.

## Shaping the arc

<video src="/basics_arc_shape.webm" autoplay loop muted playsinline></video>

`startDegrees` is the screen angle where `degree` is `0f`. Read it like a clock: `0f` is 12 o'clock, `90f` is 3, `180f` is 6 and `270f` is 9. `sweepDegrees` is how far the user can turn from there. It defaults to a full `360f`, and can go past it for dials that turn several times.

```kotlin
Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    startDegrees = 225f,   // about 7:30
    sweepDegrees = 270f,   // three quarters of the way around
)
```

## Snapping

<video src="/basics_snapping.webm" autoplay loop muted playsinline></video>

Rotation is continuous by default. Give it `interval` or `steps` and it snaps:

```kotlin
interval = 15f   // a stop every 15°
steps = 12       // 12 evenly spaced stops across the sweep
```

Use `steps` when you know how many positions you want, and `interval` when you care about the spacing. If you set both, `steps` wins. The end of the sweep is always a stop, even when the interval doesn't divide it evenly.

## Reading the value

<video src="/basics_mapped_value.webm" autoplay loop muted playsinline></video>

`degree` is the raw angle, from `0f` to `sweepDegrees`. Two readings on `DialState` are usually handier: `value` runs from `0f` to `1f` across the sweep, and `mappedValue` rescales it into a `valueRange` you pick.

The easiest way to read them outside the dial is to hold the state yourself, with the [state-based API](/components/state-based-api/):

```kotlin
val state = rememberDialState()

Dial(
    state = state,
    sweepDegrees = 270f,
    valueRange = 0f..100f,
)

Text("${state.mappedValue.toInt()}°C")
```

A custom `thumb` or `track` is handed the same `state`, so you can also draw the value right on the dial. See [Custom Thumb & Track](/components/customization/).

## Counterclockwise

<video src="/basics_counterclockwise.webm" autoplay loop muted playsinline></video>

Set `clockwise = false` and the thumb travels the other way. `degree`, `value` and `startDegrees` mean the same thing as before.

## Sizing and position

The dial is centered in its bounds, and its radius is half the width. Pass a `layout` to measure the radius against the height, shrink it to make room for labels, or move the center:

```kotlin
Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    modifier = Modifier.size(200.dp, 110.dp),
    startDegrees = 270f,
    sweepDegrees = 180f,
    layout = DialLayout.height(),   // radius from the height, not the width
)
```

[DialLayout](/reference/dial-layout/) has the details, including a gauge anchored to the bottom edge.

## Disabling the dial

`enabled = false` keeps the dial on screen but ignores drags, and drops the hand cursor on desktop.
