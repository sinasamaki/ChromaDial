---
title: Custom Thumb & Track
description: Build fully custom thumb and track composables for complete visual control.
---

When colors aren't enough, replace the thumb and track entirely. `thumb` and `track` are plain composable lambdas, and both receive the `DialState`, which has everything needed to draw the dial.

```kotlin
Dial(
    degree = degree,
    onDegreeChange = { degree = it },
    thumb = { state -> MyThumb(state) },
    track = { state -> MyTrack(state) },
)
```

## Custom thumb

The thumb is the handle the user drags. `Dial` positions and rotates it for you, so you only describe how it looks.

```kotlin
thumb = { state ->
    Box(
        Modifier
            .size(32.dp)
            .background(
                brush = Brush.verticalGradient(listOf(Blue500, Cyan400)),
                shape = CircleShape,
            )
            .border(2.dp, White, CircleShape)
    )
}
```

### Invisible thumb

When the track shows everything, hide the thumb but keep it grabbable. An empty box still takes drags:

```kotlin
thumb = { Box(Modifier.fillMaxSize()) }
```

<div class="live-demo live-visual">
  <video data-src="/custom_invisible_thumb.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="custom-invisible-thumb" data-fixed-size></div></div>
</div>

### Reacting to overshoot

`state.overshootDegrees` is non-zero while the user drags past either end. Here the thumb squashes as it's pulled:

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

<div class="live-demo live-visual">
  <video data-src="/custom_overshoot.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="custom-overshoot" data-fixed-size></div></div>
</div>

## Custom track

The track fills the dial's bounds and sits behind the thumb. It's where the arc, ticks and labels go.

### Arc track

ChromaDial's `drawArc` extension measures angles the same way the dial does, with 0° at 12 o'clock. Its `radius` is the outer edge of the stroke, so a thick arc never spills past the dial:

```kotlin
track = { state ->
    val sweepAngle = state.degreeRange.endInclusive - state.degreeRange.start

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                // Background arc
                drawArc(
                    color = Zinc700,
                    startAngle = state.startDegrees,
                    sweepAngle = sweepAngle,
                    radius = state.radius,
                    strokeWidth = 8.dp,
                )

                // Progress arc
                drawArc(
                    color = Blue500,
                    startAngle = state.startDegrees,
                    sweepAngle = state.degree,
                    radius = state.radius,
                    strokeWidth = 8.dp,
                )
            }
    )
}
```

### Gradient arc

Pass a `Brush` instead of a `Color` for a gradient:

```kotlin
drawArc(
    brush = Brush.sweepGradient(listOf(Cyan400, Blue500, Violet500)),
    startAngle = state.startDegrees,
    sweepAngle = state.degree,
    radius = state.radius,
    strokeWidth = 16.dp,
)
```

### Tick marks

`drawEveryInterval` runs your drawing at every interval along the arc. Before each call it moves the canvas origin to that spot and turns it to follow the arc, so you draw at `Offset.Zero` and `+y` points toward the center:

```kotlin
track = { state ->
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                drawEveryInterval(
                    interval = 30f,
                    startDegrees = state.startDegrees,
                    sweepDegrees = state.degreeRange.endInclusive - state.degreeRange.start,
                    center = state.center,
                    radius = state.radius,
                    currentDegree = state.degree,
                ) { data ->
                    drawLine(
                        color = if (data.inActiveRange) Blue500 else Zinc500,
                        start = Offset.Zero,          // the interval position
                        end = Offset(0f, 15f),        // +y = inward
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }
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

```kotlin
drawEveryInterval(
    interval = 30f,
    startDegrees = 180f,
    sweepDegrees = 275f,
    radius = state.radius,
    currentDegree = state.degree,
    orientation = IntervalOrientation.None,
) { data ->
    // place content yourself using data.position / data.intervalDegree
}
```

### Value display

The track is an ordinary composable, so it can hold any content, like the value in the middle:

```kotlin
track = { state ->
    Box(Modifier.fillMaxSize()) {
        Text(
            text = "${(state.value * 100).toInt()}%",
            modifier = Modifier.align(Alignment.Center),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
```

## Labels with DialInterval

`drawEveryInterval` draws. To place composables, like `Text`, at each interval, use `DialInterval`:

```kotlin
track = { state ->
    DialInterval(
        state = state,
        modifier = Modifier.fillMaxSize(),
        interval = 30f,
        currentDegree = state.degree,
        orientation = IntervalOrientation.PositionOnly,   // keep labels upright
    ) { data ->
        Text(
            text = "${data.intervalDegree.toInt()}°",
            color = if (data.inActiveRange) Blue500 else Zinc500,
            fontSize = 12.sp,
        )
    }
}
```

It takes the same `orientation` as `drawEveryInterval`, with the same default, so labels follow the arc unless you ask for `PositionOnly`.

Without a `DialState`, pass the geometry yourself:

```kotlin
DialInterval(
    startDegrees = 180f,
    sweepDegrees = 275f,
    radius = state.radius,   // null = use layout width
    interval = 30f,
    currentDegree = state.degree,
) { data ->
    Text("${data.index}")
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
| `degree` | Current rotation in degrees (0 to sweepDegrees) |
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

```kotlin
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
        thumb = { state ->
            Box(
                Modifier
                    .size(24.dp)
                    .background(
                        brush = Brush.radialGradient(listOf(White, Blue500)),
                        shape = CircleShape,
                    )
                    .border(2.dp, White, CircleShape)
            )
        },
        track = { state ->
            val sweepAngle = state.degreeRange.endInclusive - state.degreeRange.start

            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawArc(
                            color = Zinc700,
                            startAngle = state.startDegrees,
                            sweepAngle = sweepAngle,
                            radius = state.radius,
                            strokeWidth = 16.dp,
                        )

                        drawArc(
                            brush = Brush.sweepGradient(listOf(Cyan400, Blue500, Violet500)),
                            startAngle = state.startDegrees,
                            sweepAngle = state.degree,
                            radius = state.radius,
                            strokeWidth = 16.dp,
                        )
                    }
            ) {
                Text(
                    text = "${(state.value * 100).toInt()}%",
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
