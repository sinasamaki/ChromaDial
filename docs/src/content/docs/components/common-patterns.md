---
title: Common Patterns
description: Practical examples for common dial configurations.
---

Most dials are one of a handful of shapes. Here are the usual ones, ready to copy.

## Full Circle Dial

A whole circle starting at 12 o'clock. The thumb can travel all the way around.

<div class="live-demo live-visual">
  <video data-src="/basics_full_circle.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-full-circle" data-fixed-size></div></div>
</div>

```kotlin
var degree by remember { mutableFloatStateOf(0f) }

Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    modifier = Modifier.size(200.dp),
    startDegrees = 0f,
    sweepDegrees = 360f,
)
```

A full circle still has a start and an end: drag past 360° and the thumb stops with an overshoot. To let it wrap around instead, pass `loop = true`. See [Loop](/components/loop/).

## Semi-Circle

A half circle across the top of a wide box. `DialLayout.height()` measures the radius against the height instead of the width, so the arc fits the box.

<div class="live-demo live-visual half">
  <video data-src="/basics_semi_circle.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-semi-circle" data-fixed-size></div></div>
</div>

```kotlin
var degree by remember { mutableFloatStateOf(90f) }

Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    modifier = Modifier.size(200.dp, 100.dp),
    startDegrees = 270f,
    sweepDegrees = 180f,
    layout = DialLayout.height(),
)
```

For a gauge that sits on the bottom edge, move the center down onto it and let the radius fill the whole height. See [DialLayout](/reference/dial-layout/):

```kotlin
layout = DialLayout(
    radiusMode = RadiusMode.HEIGHT,
    radiusFraction = 1f,
    center = Offset(0.5f, 1f),   // center on the bottom edge
)
```

## Stepped Selector

Fixed stops, like the mode dial on a camera. `interval` makes it snap, and `animateFloatAsState` makes the thumb glide into each stop instead of jumping.

<div class="live-demo live-visual">
  <video data-src="/basics_stepped.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-stepped" data-fixed-size></div></div>
</div>

```kotlin
var degree by remember { mutableFloatStateOf(90f) }
val animatedDegree by animateFloatAsState(degree)

Dial(
    degree = animatedDegree,
    onDegreeChange = { degree = it },
    modifier = Modifier.size(200.dp),
    startDegrees = -90f,
    sweepDegrees = 220f,
    interval = 20f,
)
```

## Multi-Rotation

Past 360°, the default track stacks every finished turn as a fading outer ring. Good for timers, and for fine control over a long range.

<div class="live-demo live-visual">
  <video data-src="/basics_multi_rotation.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-multi-rotation" data-fixed-size></div></div>
</div>

```kotlin
val sweepDegrees = 360f * 4
var degree by remember { mutableFloatStateOf(sweepDegrees) }

Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    modifier = Modifier.size(300.dp),
    sweepDegrees = sweepDegrees,
    interval = 6f,
)
```

## Programmatic Animation

Hold the state with the [state-based API](/components/state-based-api/) and move the dial with `state.animateTo()`.

<div class="live-demo live-visual">
  <video data-src="/basics_programmatic.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-programmatic" data-fixed-size></div></div>
</div>

```kotlin
val state = rememberDialState()
val scope = rememberCoroutineScope()

Dial(state = state, sweepDegrees = 360f)

Button(onClick = { scope.launch { state.animateTo(180f) } }) {
    Text("Go to halfway")
}
```
