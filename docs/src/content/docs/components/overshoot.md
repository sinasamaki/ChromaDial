---
title: Overshoot
description: Configure the rubber-band stretch when the dial is dragged past its ends.
---

Drag past either end of a dial and it doesn't stop dead. It stretches a little with your finger, then springs back when you let go.

<div class="live-demo live-visual">
  <video data-src="/state_overshoot.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="state-overshoot" data-fixed-size></div></div>
</div>

## How far it stretches

`overshootDecay` sets how strongly the drag is dampened past the end. It defaults to `0.5f`. At `0f` the thumb follows the finger one to one, and at `1f` it doesn't stretch at all.

```kotlin
Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    overshootDecay = 0.3f,   // stretches further
)
```

## How it springs back

`overshootAnimationSpec` is the animation back to the end after release, `spring()` by default. A bouncier spring makes it rebound:

```kotlin
Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    overshootAnimationSpec = spring(
        stiffness = Spring.StiffnessMedium,
        dampingRatio = Spring.DampingRatioMediumBouncy,
    ),
)
```

A [fling](/components/fling/) that reaches an end carries its leftover speed into this spring, so a hard flick hits the end harder. A [looping](/components/loop/) dial has no ends, so it never overshoots.

## Using it in your own thumb and track

In a [custom thumb or track](/components/customization/), `state.overshootDegrees` says how far past the end the user is pulling. It's `0f` inside the range, negative past the start and positive past the end. Here the thumb squashes as it's pulled:

```kotlin
thumb = { state ->
    val scale = 1f - (state.overshootDegrees.absoluteValue / 180f).coerceIn(0f, 0.3f)
    Box(
        Modifier
            .size(32.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(Blue500, CircleShape)
    )
}
```

The value already has `overshootDecay` applied, so it matches what the default track shows.
