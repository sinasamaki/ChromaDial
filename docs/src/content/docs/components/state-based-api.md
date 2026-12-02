---
title: State-based API
description: Hold the dial's state yourself to read it anywhere and move it from code.
---

The controlled `Dial`, with `degree` and `onDegreeChange`, is enough until you want to read the value somewhere else or move the dial from code. Then hold a `DialState`:

```kotlin
val state = rememberDialState(initialDegree = 0f)

Dial(
    state = state,
    sweepDegrees = 270f,
    valueRange = 0f..100f,
)

Text("${state.mappedValue.toInt()}")
```

Dragging writes `state.degree` directly, so `state.value` and `state.mappedValue` are always current, anywhere you can see `state`. If you also want a callback, pass `onDegreeChange`.

The state only holds the position. Everything else (sweep, snapping, range, direction) is passed to `Dial`, which applies it onto the state each time it composes. Changing any of it never resets the dial.

The custom overload takes the same state:

```kotlin
Dial(
    state = state,
    startDegrees = 180f,
    sweepDegrees = 275f,
    thumb = { s -> CustomThumb(s) },
    track = { s -> CustomTrack(s) },
)
```

## Moving the dial from code

`animateTo` is a suspend function that moves the thumb to a degree:

```kotlin
val scope = rememberCoroutineScope()

Button(onClick = { scope.launch { state.animateTo(0f) } }) {
    Text("Reset")
}
```

<div class="live-demo live-visual">
  <video data-src="/basics_programmatic.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-programmatic" data-fixed-size></div></div>
</div>

It uses a spring by default. Pass any `animationSpec` for a different feel:

```kotlin
state.animateTo(
    targetDegree = 180f,
    animationSpec = tween(durationMillis = 600, easing = EaseInOutCubic),
)
```

A drag or a new `animateTo` interrupts one that's still running, and so does a [fling](/components/fling/).

## Parameters

`rememberDialState` takes one: `initialDegree`, `0f` by default. It's clamped to the sweep once `Dial` applies its config.

Everything else goes on `Dial`:

| Parameter | Default | Description |
|-----------|---------|-------------|
| `startDegrees` | `0f` | Screen angle where `degree` is `0f` |
| `sweepDegrees` | `360f` | How far the dial can turn |
| `interval` | `0f` | Degrees between snap points, `0f` for none |
| `steps` | `0` | Number of evenly spaced stops. Wins over `interval` when set |
| `layout` | `DialLayout()` | How the radius and center are worked out. See [DialLayout](/reference/dial-layout/) |
| `valueRange` | `0f..1f` | Range that `mappedValue` maps to |
| `clockwise` | `true` | Direction of travel |
| `enabled` | `true` | Whether drags are accepted |
| `overshootDecay` | `0.5f` | How much a drag past the end is dampened. See [Overshoot](/components/overshoot/) |
| `overshootAnimationSpec` | `spring()` | How it springs back after an overshoot |
| `fling` | `null` | Momentum after a quick release. See [Fling](/components/fling/) |
| `loop` | `false` | Wrap around instead of stopping at the ends. See [Loop](/components/loop/) |
| `onDegreeChange` | `null` | Called with each new degree |
| `onDegreeChangeFinished` | `null` | Called once the dial settles after a drag |

Every property on the state is in the [DialState reference](/reference/dial-state/).
