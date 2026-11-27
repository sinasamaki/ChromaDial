---
title: DialState
description: API reference for the DialState class.
---

`DialState` holds a dial's position and everything a custom thumb or track needs to draw it.

```kotlin
@Stable
class DialState(
    initialDegree: Float = 0f,
)
```

Create one in a composable with `rememberDialState(initialDegree)`. The state only owns the position. Every other property below is read-only from outside and set by the `Dial` composable from its parameters, each time it composes, so changing a parameter never resets `degree`.

## Position

### degree
**Type:** `Float`, read and write

The current angle, measured from `startDegrees`. It runs from `0f` to `sweepDegrees`. On a [looping](/components/loop/) dial it never reaches `sweepDegrees`, because that point is `0f` again.

### value
**Type:** `Float`

`degree` as a fraction of the sweep, from `0f` at the start to `1f` at the end.

```
value = degree / sweepDegrees
```

### mappedValue
**Type:** `Float`

`value` rescaled into `valueRange`. With `valueRange = 16f..28f`, a dial at the halfway point reads `22f`.

```
mappedValue = valueRange.start + value * (valueRange.endInclusive - valueRange.start)
```

### absoluteDegree
**Type:** `Float`

The thumb's angle on screen, with 0° at 12 o'clock: `startDegrees + degree`, or `startDegrees - degree` when `clockwise` is false. Use it when drawing something that has to line up with the thumb.

### degreeRange
**Type:** `ClosedFloatingPointRange<Float>`

Always `0f..sweepDegrees`.

## Configuration

These mirror the `Dial` parameters of the same name.

| Property | Type | What it is |
|----------|------|------------|
| `startDegrees` | `Float` | Screen angle where `degree` is `0f` |
| `sweepDegrees` | `Float` | How far the dial can turn |
| `interval` | `Float` | Degrees between snap points, `0f` for none. `steps` on `Dial` is turned into this |
| `layout` | `DialLayout` | How the radius and center are worked out |
| `valueRange` | `ClosedFloatingPointRange<Float>` | Range that `mappedValue` maps to |
| `clockwise` | `Boolean` | Direction of travel |
| `enabled` | `Boolean` | Whether drags are accepted |
| `loop` | `Boolean` | Whether the dial wraps around at the ends |
| `fling` | `DialFling?` | Momentum after a quick release, or `null` |
| `overshootDecay` | `Float` | How much a drag past the end is dampened |
| `overshootAnimationSpec` | `AnimationSpec<Float>` | How it springs back after an overshoot |
| `onDegreeChangeFinished` | `(() -> Unit)?` | Called once the dial settles after a drag |

## Layout

### radius
**Type:** `Float`

The dial's radius in pixels, from `layout` and the space the dial was given. It's the outer edge of the track, so the thumb's center sits `thumbSize / 2` inside it.

### center
**Type:** `Offset`

The dial's center in pixels, inside its own bounds.

### thumbSize
**Type:** `Float`

The thumb's measured width in pixels. It's `0f` until the thumb has been laid out once.

## Motion

### overshootDegrees
**Type:** `Float`

How far past either end the user is pulling, with `overshootDecay` applied. `0f` inside the range, negative past the start, positive past the end. It returns to `0f` as the dial springs back. See [Overshoot](/components/overshoot/).

### isFlinging
**Type:** `Boolean`

`true` while the dial keeps turning on its own after a quick release. See [Fling](/components/fling/).

## Methods

### animateTo

```kotlin
suspend fun animateTo(
    targetDegree: Float,
    animationSpec: AnimationSpec<Float> = spring(),
)
```

Moves the dial to `targetDegree`, clamped to the sweep. On a looping dial the target is wrapped instead, and the dial goes the shorter way around. A drag, a fling or another `animateTo` interrupts it.

```kotlin
val scope = rememberCoroutineScope()

Button(onClick = { scope.launch { state.animateTo(180f) } }) {
    Text("Go to 180°")
}
```

### calculateSnappedValue

```kotlin
fun calculateSnappedValue(value: Float): Float
```

The nearest snap point to `value`. With `interval` at `0f` it only clamps to the sweep. The end of the sweep always counts as a snap point, even when the interval doesn't divide it. On a looping dial, `value` is wrapped first and the end snaps to `0f`, since they're the same spot.
