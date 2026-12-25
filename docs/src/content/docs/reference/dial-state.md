---
title: DialState
description: API reference for the DialState class.
---

`DialState` holds a dial's position and everything a custom thumb or track needs to draw it.

```kotlin
@Stable
class DialState(
    initialDegree: Float = 0f,
    initialMappedValue: Float? = null,
)
```

Create one in a composable with `rememberDialState()`, giving it a starting position as `initialMappedValue`, in the dial's `valueRange`, or as `initialDegree`. The state only owns the position. Every other property below is read-only from outside and set by the `Dial` composable from its parameters, each time it composes, so changing a parameter never resets `degree`.

## Position

### degree
**Type:** `Float`, read and write

How far the dial has turned from its start, from `0f` to `sweepDegrees`. It's relative to `startDegrees` and grows in the dial's own direction, so it's not a screen angle. For that, see [absoluteDegree](#absolutedegree). On a [looping](/components/loop/) dial it never reaches `sweepDegrees`, because that point is `0f` again.

### value
**Type:** `Float`

`degree` as a fraction of the sweep, from `0f` at the start to `1f` at the end.

```
value = degree / sweepDegrees
```

### mappedValue
**Type:** `Float`, read and write

`value` rescaled into `valueRange`. With `valueRange = 16f..28f`, a dial at the halfway point reads `22f`.

```
mappedValue = valueRange.start + value * (valueRange.endInclusive - valueRange.start)
```

Setting it moves the dial there at once, clamped to the range. Like setting `degree`, it doesn't snap or call `onDegreeChange`. Before a dial has composed with the state, it sets where the dial will start.

To show a whole number, use `mappedValue.roundToInt()`. `toInt()` can be one too low, because `3f` can come back as `2.9999998f`.

### absoluteDegree
**Type:** `Float`

The thumb's angle on screen, with 0° at 12 o'clock: `startDegrees + degree`, or `startDegrees - degree` when `clockwise` is false. Read-only. Use it when drawing something that has to line up with the thumb. To move the dial, set `mappedValue` or `degree`.

### degreeRange
**Type:** `ClosedFloatingPointRange<Float>`

Always `0f..sweepDegrees`.

## Configuration

These mirror the `Dial` parameters of the same name, with the same types.

| Property | What it is |
|----------|------------|
| `startDegrees` | Screen angle where the dial starts, with `0f` at 12 o'clock |
| `sweepDegrees` | How far the dial can turn |
| `interval` | Degrees between snap points, `0f` for none. `steps` on `Dial` is turned into this |
| `layout` | How the radius and center are worked out |
| `valueRange` | Range that `mappedValue` maps to |
| `clockwise` | Direction of travel |
| `enabled` | Whether drags are accepted |
| `loop` | Whether the dial wraps around at the ends |
| `fling` | Momentum after a quick release, or `null` |
| `overshootDecay` | How much a drag past the end is dampened |
| `overshootAnimationSpec` | How it springs back after an overshoot |
| `onDegreeChangeFinished` | Called once the dial settles after a drag |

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

### animateToMappedValue

```kotlin
suspend fun animateToMappedValue(
    targetValue: Float,
    animationSpec: AnimationSpec<Float> = spring(),
)
```

Moves the dial until `mappedValue` is `targetValue`, clamped to `valueRange`. Otherwise it works like `animateTo`.

### animateTo

```kotlin
suspend fun animateTo(
    targetDegree: Float,
    animationSpec: AnimationSpec<Float> = spring(),
)
```

Moves the dial to `targetDegree`, measured from the start like `degree` and clamped to the sweep. On a looping dial the target is wrapped instead, and the dial goes the shorter way around. A drag, a fling or another `animateTo` interrupts it.

```kotlin collapse={1-12}
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.rememberDialState
import kotlinx.coroutines.launch

@Composable
fun DegreeDial() {
    val state = rememberDialState(initialMappedValue = 40f)
    val scope = rememberCoroutineScope()

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Dial(
            state = state,
            modifier = Modifier.size(200.dp),
            sweepDegrees = 270f,
            valueRange = 0f..100f,
        )
        Button(onClick = { scope.launch { state.animateTo(180f) } }) {
            Text("Go to 180°")
        }
    }
}
```

### calculateSnappedValue

```kotlin
fun calculateSnappedValue(value: Float): Float
```

The nearest snap point to `value`. With `interval` at `0f` it only clamps to the sweep. The end of the sweep always counts as a snap point, even when the interval doesn't divide it. On a looping dial, `value` is wrapped first and the end snaps to `0f`, since they're the same spot.
