---
title: Custom Thumb & Track
description: Build fully custom thumb and track composables for complete visual control.
---

When colors aren't enough, replace the thumb and track entirely. `thumb` and `track` are plain composable lambdas, and both receive the `DialState`, which has everything needed to draw the dial.

```kotlin collapse={1-14}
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
import com.sinasamaki.chroma.dial.DialState
import com.sinasamaki.chroma.dial.drawArc
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun CustomDial() {
    Dial(
        state = rememberDialState(initialDegree = 120f),
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        thumb = { MyThumb() },
        track = { state -> MyTrack(state) },
    )
}

@Composable
fun MyThumb() {
    Box(Modifier.size(24.dp).background(Color(0xFF2B7FFF), CircleShape))
}

@Composable
fun MyTrack(state: DialState) {
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                drawArc(
                    color = Color(0xFF3F3F46),
                    startAngle = state.startDegrees,
                    sweepAngle = state.sweepDegrees,
                    radius = state.radius,
                    strokeWidth = 8.dp,
                )
            }
    )
}
```

## Custom thumb

The thumb is the handle the user drags. `Dial` positions and rotates it for you, so you only describe how it looks.

```kotlin collapse={1-15}
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.drawArc
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun GradientThumbDial() {
    Dial(
        state = rememberDialState(initialDegree = 120f),
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        thumb = {
            Box(
                Modifier
                    .size(32.dp)
                    .background(
                        brush = Brush.verticalGradient(listOf(Color(0xFF2B7FFF), Color(0xFF00D3F2))),
                        shape = CircleShape,
                    )
                    .border(2.dp, Color.White, CircleShape)
            )
        },
        track = { state ->
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawArc(
                            color = Color(0xFF3F3F46),
                            startAngle = state.startDegrees,
                            sweepAngle = state.sweepDegrees,
                            radius = state.radius,
                            strokeWidth = 8.dp,
                        )
                    }
            )
        },
    )
}
```

### Invisible thumb

When the track shows everything, hide the thumb but keep it grabbable. An empty box still takes drags, as long as it has a size:

```kotlin collapse={1-11}
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.drawArc
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun InvisibleThumbDial() {
    Dial(
        state = rememberDialState(initialDegree = 120f),
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        thumb = { Box(Modifier.size(48.dp)) },   // draws nothing, still takes drags
        track = { state ->
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        // Background arc
                        drawArc(
                            color = Color(0xFF3F3F46),
                            startAngle = state.startDegrees,
                            sweepAngle = state.sweepDegrees,
                            radius = state.radius,
                            strokeWidth = 24.dp,
                        )

                        // Active arc
                        drawArc(
                            color = Color(0xFF2B7FFF),
                            startAngle = state.startDegrees,
                            sweepAngle = state.degree,
                            radius = state.radius,
                            strokeWidth = 24.dp,
                        )
                    }
            )
        },
    )
}
```

<div class="live-demo live-visual">
  <video data-src="/custom_invisible_thumb.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="custom-invisible-thumb" data-fixed-size></div></div>
</div>

### Reacting to overshoot

`state.overshootDegrees` is non-zero while the user drags past either end. Here the thumb squashes as it's pulled:

```kotlin collapse={1-15}
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.drawArc
import com.sinasamaki.chroma.dial.rememberDialState
import kotlin.math.absoluteValue

@Composable
fun SquashingThumbDial() {
    Dial(
        state = rememberDialState(initialDegree = 120f),
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        thumb = { state ->
            val scale = 1f - (state.overshootDegrees.absoluteValue / 180f).coerceIn(0f, 0.3f)
            Box(
                Modifier
                    .size(32.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .background(Color(0xFF2B7FFF), CircleShape)
            )
        },
        track = { state ->
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawArc(
                            color = Color(0xFF3F3F46),
                            startAngle = state.startDegrees,
                            sweepAngle = state.sweepDegrees,
                            radius = state.radius,
                            strokeWidth = 8.dp,
                        )
                    }
            )
        },
    )
}
```

<div class="live-demo live-visual">
  <video data-src="/custom_overshoot.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="custom-overshoot" data-fixed-size></div></div>
</div>

## Custom track

The track fills the dial's bounds and sits behind the thumb. It's where the arc, ticks and labels go.

### Arc track

ChromaDial's `drawArc` extension measures angles the same way the dial does, with 0° at 12 o'clock. Its `radius` is the outer edge of the stroke, so a thick arc never spills past the dial:

```kotlin collapse={1-13}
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
fun ArcTrackDial() {
    Dial(
        state = rememberDialState(initialDegree = 120f),
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        thumb = { Box(Modifier.size(24.dp).background(Color(0xFFFFFFFF), CircleShape)) },
        track = { state ->
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        // Background arc
                        drawArc(
                            color = Color(0xFF3F3F46),
                            startAngle = state.startDegrees,
                            sweepAngle = state.sweepDegrees,
                            radius = state.radius,
                            strokeWidth = 8.dp,
                        )

                        // Active arc
                        drawArc(
                            color = Color(0xFF2B7FFF),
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

### Gradient arc

Pass a `brush` instead of a `color` for a gradient:

```kotlin collapse={1-14}
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.drawArc
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun GradientTrackDial() {
    Dial(
        state = rememberDialState(initialDegree = 120f),
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        thumb = { Box(Modifier.size(24.dp).background(Color(0xFFFFFFFF), CircleShape)) },
        track = { state ->
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        // Background arc
                        drawArc(
                            color = Color(0xFF3F3F46),
                            startAngle = state.startDegrees,
                            sweepAngle = state.sweepDegrees,
                            radius = state.radius,
                            strokeWidth = 16.dp,
                        )

                        // Active arc
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(Color(0xFF00D3F2), Color(0xFF2B7FFF), Color(0xFF8E51FF))
                            ),
                            startAngle = state.startDegrees,
                            sweepAngle = state.degree,
                            radius = state.radius,
                            strokeWidth = 16.dp,
                        )
                    }
            )
        },
    )
}
```

### Tick marks

`drawEveryInterval` runs your drawing at every interval along the arc. Before each call it moves the canvas origin to that spot and turns it to follow the arc, so you draw at `Offset.Zero` and `+y` points toward the center:

```kotlin collapse={1-14}
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.drawEveryInterval
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun TickedDial() {
    Dial(
        state = rememberDialState(initialDegree = 120f),
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        thumb = { Box(Modifier.size(24.dp).background(Color(0xFF2B7FFF), CircleShape)) },
        track = { state ->
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawEveryInterval(
                            interval = 30f,
                            startDegrees = state.startDegrees,
                            sweepDegrees = state.sweepDegrees,
                            center = state.center,
                            radius = state.radius,
                            currentDegree = state.degree,
                        ) { data ->
                            drawLine(
                                color = if (data.inActiveRange) Color(0xFF2B7FFF) else Color(0xFF71717B),
                                start = Offset.Zero,             // the interval position
                                end = Offset(0f, 8.dp.toPx()),   // +y = inward
                                strokeWidth = 2.dp.toPx(),
                            )
                        }
                    }
            )
        },
    )
}
```

<div class="live-demo live-visual">
  <video data-src="/custom_tick_marks.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="custom-tick-marks" data-fixed-size></div></div>
</div>

Only `interval` is required. Everything else defaults to a full circle centered in the `DrawScope`.

#### Orientation

The `orientation` parameter controls how the canvas is transformed at each interval:

| Value | Effect | Draw at |
|-------|--------|---------|
| `IntervalOrientation.PositionAndRotate` *(default)* | Origin at the interval, turned to follow the arc (`+y` inward) | `Offset.Zero` |
| `IntervalOrientation.PositionOnly` | Origin at the interval, axes stay level, so content stays upright | `Offset.Zero` |
| `IntervalOrientation.None` | No transform, you place content yourself | `data.position` |

Use `PositionOnly` for anything that has to stay readable, like numbers. Use `None` when you work out the geometry yourself from `data.intervalDegree`:

```kotlin collapse={1-9}
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.IntervalOrientation
import com.sinasamaki.chroma.dial.drawEveryInterval

@Composable
fun DottedCircle() {
    Box(
        Modifier
            .size(200.dp)
            .drawBehind {
                drawEveryInterval(
                    interval = 30f,
                    radius = 90.dp.toPx(),
                    orientation = IntervalOrientation.None,
                ) { data ->
                    drawCircle(
                        color = Color(0xFF2B7FFF),
                        radius = (2 + data.index % 3).dp.toPx(),
                        center = data.position,   // nothing is moved for you
                    )
                }
            }
    )
}
```

### Value display

The track is an ordinary composable, so it can hold any content, like the value in the middle:

```kotlin collapse={1-16}
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.rememberDialState
import kotlin.math.roundToInt

@Composable
fun PercentTrackDial() {
    Dial(
        state = rememberDialState(initialDegree = 120f),
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        thumb = { Box(Modifier.size(24.dp).background(Color(0xFF2B7FFF), CircleShape)) },
        track = { state ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "${(state.value * 100).roundToInt()}%",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    )
}
```

### Tubes

`drawArc` strokes a line. `drawTubePath` fills a shape instead, so each end of the arc can have its own corners. `radius` is the middle of the tube, `tubeRadius` is half its thickness, and angles start at 12 o'clock as usual:

```kotlin collapse={1-14}
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.drawTubePath
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun TubeTrackDial() {
    Dial(
        state = rememberDialState(initialDegree = 180f),
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        thumb = { Box(Modifier.size(24.dp).background(Color(0xFFFFFFFF), CircleShape)) },
        track = { state ->
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val tubeRadius = 12.dp.toPx()
                        drawTubePath(
                            startAngleDegrees = state.startDegrees,
                            sweepAngleDegrees = state.sweepDegrees,
                            tubeRadius = tubeRadius,
                            center = state.center,
                            radius = state.radius - tubeRadius,
                            cornerRadius = RoundedCornerShape(4.dp),   // default: fully round ends
                            color = Color(0xFF2B7FFF),
                        )
                    }
            )
        },
    )
}
```

`createTubePath` returns the same shape as a `Path`, for clipping or your own drawing.

## Labels with DialInterval

`drawEveryInterval` draws. To place composables, like `Text`, at each interval, use `DialInterval`:

```kotlin collapse={1-16}
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialInterval
import com.sinasamaki.chroma.dial.IntervalOrientation
import com.sinasamaki.chroma.dial.rememberDialState
import kotlin.math.roundToInt

@Composable
fun LabeledDial() {
    Dial(
        state = rememberDialState(initialDegree = 120f),
        modifier = Modifier.size(200.dp),
        startDegrees = 225f,
        sweepDegrees = 270f,
        thumb = { Box(Modifier.size(24.dp).background(Color(0xFF2B7FFF), CircleShape)) },
        track = { state ->
            DialInterval(
                state = state,
                modifier = Modifier.fillMaxSize(),
                interval = 30f,
                currentDegree = state.degree,
                orientation = IntervalOrientation.PositionOnly,   // keep labels upright
            ) { data ->
                Text(
                    text = "${data.intervalDegree.roundToInt()}°",
                    color = if (data.inActiveRange) Color(0xFF2B7FFF) else Color(0xFF71717B),
                    fontSize = 12.sp,
                )
            }
        },
    )
}
```

It takes the same `orientation` as `drawEveryInterval`, with the same default, so labels follow the arc unless you ask for `PositionOnly`.

It works without a `Dial` too. Leave out the state and pass the geometry yourself:

```kotlin collapse={1-7}
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.DialInterval
import com.sinasamaki.chroma.dial.IntervalOrientation

@Composable
fun ClockNumbers() {
    DialInterval(
        modifier = Modifier.size(200.dp),
        startDegrees = 30f,
        sweepDegrees = 330f,
        interval = 30f,
        orientation = IntervalOrientation.PositionOnly,
    ) { data ->
        Text("${data.index + 1}")
    }
}
```

## IntervalData

Both `drawEveryInterval` and `DialInterval` provide an `IntervalData` at each position:

| Property | Type | Description |
|----------|------|-------------|
| `index` | `Int` | 0-based interval index |
| `position` | `Offset` | Pixel position on the arc |
| `rotationAngle` | `Float` | Angle of the arc here. Rotate by it to line content up with the arc (`+y` then points inward) |
| `intervalDegree` | `Float` | Degree value at this position (0..sweepDegrees space) |
| `inActiveRange` | `Boolean` | Whether within the active range |
| `progress` | `Float` | Where this interval sits in the sweep, from 0 to 1 |

## DialState properties for custom composables

Both slots get the same `DialState`. These are the properties you'll reach for most:

| Property | Description |
|----------|-------------|
| `degree` | How far the dial has turned from its start (0 to sweepDegrees) |
| `value` | Normalized 0–1 position |
| `mappedValue` | `value` mapped to `valueRange` |
| `startDegrees` | Screen angle where the arc begins |
| `absoluteDegree` | On-screen angle of the thumb (`startDegrees ± degree`) |
| `radius` | Radius in pixels (outer edge of the arc stroke) |
| `center` | Dial center in pixels (respects `layout.center`) |
| `degreeRange` | `0f..sweepDegrees` |
| `overshootDegrees` | How far past either end the user is pulling, already dampened |

## Complete example: gradient arc dial

Everything on this page in one dial: a semicircle in a wide box, a gradient on the active arc, a custom thumb, and the value underneath. Drag it.

<div class="live-demo live-visual half">
  <video data-src="/custom_gradient.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="custom-gradient" data-fixed-size></div></div>
</div>

```kotlin collapse={1-24}
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialLayout
import com.sinasamaki.chroma.dial.drawArc
import kotlin.math.roundToInt

@Composable
fun GradientArcDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp, 100.dp),
        startDegrees = 270f,
        sweepDegrees = 180f,
        layout = DialLayout.height(),
        thumb = {
            Box(
                Modifier
                    .size(24.dp)
                    .background(
                        brush = Brush.radialGradient(listOf(Color.White, Color(0xFF2B7FFF))),
                        shape = CircleShape,
                    )
                    .border(2.dp, Color.White, CircleShape)
            )
        },
        track = { state ->
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawArc(
                            color = Color(0xFF3F3F46),
                            startAngle = state.startDegrees,
                            sweepAngle = state.sweepDegrees,
                            radius = state.radius,
                            strokeWidth = 16.dp,
                        )

                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(Color(0xFF00D3F2), Color(0xFF2B7FFF), Color(0xFF8E51FF))
                            ),
                            startAngle = state.startDegrees,
                            sweepAngle = state.degree,
                            radius = state.radius,
                            strokeWidth = 16.dp,
                        )
                    }
            ) {
                Text(
                    text = "${(state.value * 100).roundToInt()}%",
                    modifier = Modifier.align(Alignment.BottomCenter),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    )
}
```

Everything else on the state is in the [DialState reference](/reference/dial-state/).
