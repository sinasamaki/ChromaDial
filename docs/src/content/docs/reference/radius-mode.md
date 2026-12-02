---
title: RadiusMode
description: API reference for the RadiusMode enum.
---

`RadiusMode` picks which side of the box a [`DialLayout`](/reference/dial-layout/) measures the radius against. It's set on `DialLayout`, not passed to `Dial` directly.

## Definition

```kotlin
enum class RadiusMode {
    WIDTH,
    HEIGHT
}
```

## Values

### WIDTH

Radius is `radiusFraction × width`. The default, and right for square dials and full circles.

```kotlin
layout = DialLayout(radiusMode = RadiusMode.WIDTH)
// or simply: DialLayout.width()
```

### HEIGHT

Radius is `radiusFraction × height`. Use it when the box is wider than it is tall, like a semicircle or a gauge, so the short side sets the size and the arc fits.

```kotlin
layout = DialLayout(radiusMode = RadiusMode.HEIGHT)
// or simply: DialLayout.height()
```

## Why it matters

Take `Modifier.size(200.dp, 100.dp)` with a 180° arc across the top:

| Mode | Radius | Result |
|------|--------|--------|
| `WIDTH` | 100dp | Too big. The arc spills out of the 100dp height |
| `HEIGHT` | 50dp | The half circle fits the box |

`radiusFraction` and `center` are on [DialLayout](/reference/dial-layout/).
