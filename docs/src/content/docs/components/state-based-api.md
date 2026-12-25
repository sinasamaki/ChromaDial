---
title: State-based API
description: Hold the dial's state yourself to read it anywhere and move it from code.
---

The controlled `Dial`, with `degree` and `onDegreeChange`, is enough until you want to work with values in your own range, read them somewhere else or move the dial from code. Then hold a `DialState`:

```kotlin collapse={1-10}
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.rememberDialState
import kotlin.math.roundToInt

@Composable
fun Thermostat() {
    val state = rememberDialState(initialMappedValue = 21f)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Dial(
            state = state,
            modifier = Modifier.size(200.dp),
            startDegrees = 225f,
            sweepDegrees = 270f,
            steps = 12,
            valueRange = 16f..28f,
        )
        Text("${state.mappedValue.roundToInt()}°C")
    }
}
```

Dragging writes `state.degree` directly, so `state.value` and `state.mappedValue` are always current, anywhere you can see `state`. If you also want a callback, pass `onDegreeChange`. The state is already updated when it runs, so you can read `state.mappedValue` inside it.

`initialMappedValue` is where the dial starts, in the units of its `valueRange`. You don't repeat the range: the state picks it up from the dial, including the [ready-made](/components/ready-made-dials/) ones. If you'd rather think in degrees, use `initialDegree`.

The state only holds the position. Everything else (sweep, snapping, range, direction) is passed to `Dial`, which applies it onto the state each time it composes. Changing any of it never resets the dial. It keeps its position, so a new `valueRange` changes what `mappedValue` reads.

There's an overload with `thumb` and `track` that takes the same state. See [Custom Thumb & Track](/components/customization/).

## Moving the dial from code

`animateToMappedValue` is a suspend function that moves the dial to a value:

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
fun ResetDial() {
    val state = rememberDialState(initialMappedValue = 40f)
    val scope = rememberCoroutineScope()

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Dial(
            state = state,
            modifier = Modifier.size(200.dp),
            sweepDegrees = 270f,
            valueRange = 0f..100f,
        )
        Button(onClick = { scope.launch { state.animateToMappedValue(0f) } }) {
            Text("Reset")
        }
    }
}
```

<div class="live-demo live-visual">
  <video data-src="/basics_programmatic.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-programmatic" data-fixed-size></div></div>
</div>

It uses a spring by default. Pass any `animationSpec` for a different feel:

```kotlin collapse={1-14}
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.tween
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
fun SlowResetDial() {
    val state = rememberDialState(initialMappedValue = 40f)
    val scope = rememberCoroutineScope()

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Dial(
            state = state,
            modifier = Modifier.size(200.dp),
            sweepDegrees = 270f,
            valueRange = 0f..100f,
        )
        Button(onClick = {
            scope.launch {
                state.animateToMappedValue(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 600, easing = EaseInOutCubic),
                )
            }
        }) {
            Text("Reset slowly")
        }
    }
}
```

`animateTo` does the same with a `degree`. To jump there without an animation, set `state.mappedValue` or `state.degree`. None of these snap, so pass a value that's on a step if the dial has them.

A drag or a new animation interrupts one that's still running, and so does a [fling](/components/fling/).

## Parameters

`rememberDialState` takes the starting position, one way or the other:

| Parameter | Default | Description |
|-----------|---------|-------------|
| `initialDegree` | `0f` | Degrees from the start, clamped to the sweep |
| `initialMappedValue` | `null` | A value in the dial's `valueRange`, clamped to it. Wins over `initialDegree` when set |

Everything else goes on `Dial`:

| Parameter | Default | Description |
|-----------|---------|-------------|
| `startDegrees` | `0f` | Screen angle where the dial starts, with `0f` at 12 o'clock |
| `sweepDegrees` | `360f` | How far the dial can turn |
| `interval` | `0f` | Degrees between snap points, `0f` for none |
| `steps` | `0` | Number of equal steps to split the sweep into. Wins over `interval` when set |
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
