---
title: Fling
description: Let the dial keep turning after a quick release, and carry that speed into the overshoot.
---

With fling turned on, a quick flick doesn't stop when your finger lifts. The dial keeps the speed it was released at and slows down until it stops. If it reaches either end while still moving, the leftover speed goes into the [overshoot](/components/overshoot/), so a fast fling pushes further past the end than a slow one.

<div class="live-demo live-visual">
  <video data-src="/fling.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="fling" data-fixed-size></div></div>
</div>

Fling is off by default. Turn it on with the `fling` parameter, which every `Dial` overload and every [ready-made dial](/components/ready-made-dials/) accepts:

```kotlin
Dial(
    state = state,
    sweepDegrees = 360f * 4,
    interval = 15f,
    fling = DialFling.Default,
)
```

With `interval` or `steps` set, the dial snaps to each point as it passes, the same as while dragging, and stops on one.

On a [looping](/components/loop/) dial there are no ends to hit, so a fling spins straight through the seam until it slows down and stops.

## Tuning

### `DialFling.friction`

The quickest way to change how far a fling travels. Higher friction stops the dial sooner.

```kotlin
fling = DialFling.friction(2f)    // stops in about half the distance
fling = DialFling.friction(0.5f)  // spins about twice as far
```

### `DialFling(decay, velocityThreshold)`

For full control, pass any `DecayAnimationSpec<Float>`. Its values are in degrees.

| Parameter | Default | What it does |
|-----------|---------|--------------|
| `decay` | `exponentialDecay()` | How the speed falls off after release |
| `velocityThreshold` | `90f` | Minimum release speed, in degrees per second, that starts a fling. Slower releases settle where they are. |

```kotlin
fling = DialFling(
    decay = exponentialDecay(frictionMultiplier = 1.5f),
    velocityThreshold = 200f,
)
```

How hard the dial hits the end is shaped by `overshootDecay` and `overshootAnimationSpec`. A bouncy spring makes a fast fling rebound off the end.

## Reacting to a fling

`DialState.isFlinging` is `true` while the dial is still turning on its own after release. The demo above uses it to color the number.

```kotlin
Text(
    "${state.degree.toInt()}°",
    color = if (state.isFlinging) Lime400 else Zinc400,
)
```

`onDegreeChangeFinished` waits for the dial to stop. When a release starts a fling, it fires once the fling and any overshoot have settled, so you get the final value. When there's no fling, it fires as soon as the drag ends, same as before.

Grabbing the dial again stops a fling right away, and so does `state.animateTo`.
