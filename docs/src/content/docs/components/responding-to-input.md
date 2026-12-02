---
title: Responding to Input
description: React to drag, hover, and release events from the Dial.
---

A dial reports what the user is doing the standard Compose way: an `InteractionSource` for dragging and hovering, `onDegreeChange` while the value moves, and `onDegreeChangeFinished` when it's done.

<div class="live-demo live-visual">
  <video data-src="/input_interaction.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="input-interaction" data-fixed-size></div></div>
</div>

## Dragging and hovering

Pass a `MutableInteractionSource` and collect from it like any other component:

```kotlin
val interactionSource = remember { MutableInteractionSource() }
val isDragging by interactionSource.collectIsDraggedAsState()
val isHovered by interactionSource.collectIsHoveredAsState()

Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    interactionSource = interactionSource,
)

Text(
    text = when {
        isDragging -> "Dragging"
        isHovered -> "Hovering"
        else -> "Idle"
    }
)
```

## When the user lets go

`onDegreeChangeFinished` fires once per drag, with the final value:

```kotlin
Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    onDegreeChangeFinished = {
        println("Settled at $degree°")
    },
)
```

It's the place for anything that shouldn't run on every frame of a drag, like saving a setting. With a [fling](/components/fling/), it waits until the dial stops spinning.

## Gliding between stops

With `interval` or `steps`, the thumb jumps from stop to stop. To make it glide, animate the degree you pass in and keep the real one in state:

```kotlin
var degree by remember { mutableFloatStateOf(0f) }
val animatedDegree by animateFloatAsState(
    targetValue = degree,
    animationSpec = spring(
        stiffness = Spring.StiffnessHigh,
        dampingRatio = Spring.DampingRatioLowBouncy,
    )
)

Dial(
    degree = animatedDegree,
    onDegreeChange = { degree = it },
    interval = 30f,
)
```

`degree` holds the stop and `animatedDegree` chases it.

## Disabling the dial

`enabled = false` keeps the dial on screen but ignores drags, and drops the hand cursor on desktop:

```kotlin
Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    enabled = isEditable,
)
```
