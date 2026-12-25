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

```kotlin collapse={1-9}
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial

@Composable
fun StretchyDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
        sweepDegrees = 270f,
        overshootDecay = 0.3f,   // stretches further
    )
}
```

## How it springs back

`overshootAnimationSpec` is the animation back to the end after release, `spring()` by default. A bouncier spring makes it rebound:

```kotlin collapse={1-11}
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial

@Composable
fun BouncyDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
        sweepDegrees = 270f,
        overshootAnimationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioMediumBouncy,
        ),
    )
}
```

A [fling](/components/fling/) that reaches an end carries its leftover speed into this spring, so a hard flick hits the end harder. A [looping](/components/loop/) dial has no ends, so it never overshoots.

## Using it in your own thumb and track

In a [custom thumb or track](/components/customization/), `state.overshootDegrees` says how far past the end the user is pulling. It's `0f` inside the range, negative past the start and positive past the end. Here the thumb squashes as it's pulled:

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

The value already has `overshootDecay` applied, so it matches what the default track shows.
