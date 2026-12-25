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

```kotlin collapse={1-15}
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial

@Composable
fun InteractionDial() {
    var degree by remember { mutableFloatStateOf(0f) }
    val interactionSource = remember { MutableInteractionSource() }
    val isDragging by interactionSource.collectIsDraggedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Dial(
            degree = degree,
            onDegreeChange = { degree = it },
            modifier = Modifier.size(200.dp),
            interactionSource = interactionSource,
        )
        Text(
            text = when {
                isDragging -> "Dragging"
                isHovered -> "Hovering"
                else -> "Idle"
            }
        )
    }
}
```

## When the user lets go

`onDegreeChangeFinished` fires once per drag, with the final value:

```kotlin collapse={1-6}
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun SavingDial(onSave: (Float) -> Unit) {
    val state = rememberDialState()

    Dial(
        state = state,
        modifier = Modifier.size(200.dp),
        sweepDegrees = 270f,
        valueRange = 0f..100f,
        onDegreeChangeFinished = { onSave(state.mappedValue) },
    )
}
```

It's the place for anything that shouldn't run on every frame of a drag, like saving a setting. With a [fling](/components/fling/), it waits until the dial stops spinning.

## Gliding between stops

With `interval` or `steps`, the thumb jumps from stop to stop. To make it glide, animate the degree you pass in and keep the real one in state:

```kotlin collapse={1-12}
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
fun GlidingDial() {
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
        modifier = Modifier.size(200.dp),
        interval = 30f,
    )
}
```

`degree` holds the stop and `animatedDegree` chases it.

## Disabling the dial

`enabled = false` keeps the dial on screen but ignores drags, and drops the hand cursor on desktop:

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
fun EditableDial(isEditable: Boolean) {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
        enabled = isEditable,
    )
}
```
