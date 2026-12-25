---
name: chromadial
description: Build circular dials, knobs, gauges, thermostats, timers and rotary selectors in Compose Multiplatform or Jetpack Compose with the ChromaDial library (com.sinasamaki:chroma-dial). Use when adding or changing a dial or knob, or when code imports com.sinasamaki.chroma.dial.
---

# ChromaDial

A `Dial` is a thumb the user drags around an arc. Everything is in the package `com.sinasamaki.chroma.dial`.

The API is still alpha and changes between versions. Check which version the project uses, and if something here doesn't compile, look it up in the docs instead of guessing:

- Index of all pages: https://chromadial.sinasamaki.com/llms.txt
- Everything in one file: https://chromadial.sinasamaki.com/llms-full.txt
- Dependency and current version: https://chromadial.sinasamaki.com/guides/installation.md

## Pick an API

| You need | Use |
|----------|-----|
| A finished look: Material slider, tick gauge, glowing tube | `MaterialDial`, `ProgressGaugeDial`, `TubeDial` |
| A value in a range, like 16 to 28 | `Dial(state = …, valueRange = …)` with `rememberDialState` |
| To own the raw position yourself | `Dial(degree = …, onDegreeChange = …)` |
| Different colors only | `colors = DialColors.default(…)` |
| A different look | `thumb = { … }` and `track = { state -> … }` |

Start with the state-based `Dial` unless there's a reason not to.

## A dial with a value

```kotlin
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
            startDegrees = 225f,    // starts at about 7:30
            sweepDegrees = 270f,    // and turns three quarters of the way around
            steps = 12,             // one step per degree Celsius
            valueRange = 16f..28f,
        )
        Text("${state.mappedValue.roundToInt()}°C")
    }
}
```

- Move it from code with `state.animateToMappedValue(21f)` in a coroutine, or jump with `state.mappedValue = 21f`.
- To send changes to a view model, read `state.mappedValue` inside `onDegreeChange` (every change) or `onDegreeChangeFinished` (once, when the dial settles). The state is already updated in both.

## A custom thumb and track

```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.drawArc
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun CustomDial() {
    Dial(
        state = rememberDialState(initialDegree = 120f),
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        // The dial places the thumb on the arc. Only draw it.
        thumb = { Box(Modifier.size(24.dp).background(Color.White, CircleShape)) },
        track = { state ->
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawArc(
                            color = Color.Gray,
                            startAngle = state.startDegrees,
                            sweepAngle = state.sweepDegrees,
                            radius = state.radius,   // outer edge of the stroke
                            strokeWidth = 8.dp,
                        )
                        drawArc(
                            color = Color.Blue,
                            startAngle = state.startDegrees,
                            sweepAngle = state.degree,
                            radius = state.radius,
                            strokeWidth = 8.dp,
                        )
                    }
            )
        },
    )
}
```

`drawEveryInterval` (ticks), `DialInterval` (composable labels) and `drawTubePath` (filled tubes) help with the rest: https://chromadial.sinasamaki.com/components/customization.md

## Watch out for

- **`degree` is not a screen angle.** It's how far the dial has turned from its start, `0f..sweepDegrees`. `startDegrees` and `state.absoluteDegree` are screen angles, with 0° at 12 o'clock and 90° at 3 o'clock. To move the dial, never pass a screen angle.
- **`state.value` is always 0 to 1.** The value in your range is `state.mappedValue`.
- **Round, don't truncate.** Use `mappedValue.roundToInt()`. `toInt()` can be one too low.
- **Always size a `Dial`.** Without `Modifier.size(…)` it shrinks to its thumb. The ready-made dials have a default size.
- **`steps` counts gaps, not positions.** `steps = 10` gives 11 positions, both ends included. With `loop = true` it gives 10. It wins over `interval`.
- **Ready-made dials don't take `steps`.** Divide their sweep instead. `MaterialDial` sweeps 275°, `ProgressGaugeDial` 180° and `TubeDial` 270°, so 24 steps on a `TubeDial` is `interval = 270f / 24`.
- **Setting a position doesn't snap or call back.** Pass a value that's on a step. `onDegreeChange` runs for drags, flings and animations, not when you set `mappedValue` or `degree`.
- **Import ChromaDial's `drawArc`** (`com.sinasamaki.chroma.dial.drawArc`). Compose's own `drawArc` has different parameters and starts at 3 o'clock.
- **Don't use the library's palette.** Names like `Lime500` are internal to ChromaDial. Use the project's theme or `Color(0xFF…)`.
- **Use `loop = true` only when the start and end are the same spot**, like a 360° sweep.
