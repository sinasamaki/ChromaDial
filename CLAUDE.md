# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

ChromaDial is a Kotlin Multiplatform library providing a customizable circular dial/knob component built with Compose Multiplatform.

## Build Commands

```bash
# Build the library
./gradlew build

# Run tests
./gradlew jvmTest

# Run the desktop sample app
./gradlew :sample:run

# Run the desktop sample app with hot reload
./gradlew :sample:hotRunJvm --auto -PmainClass=com.sinasamaki.chroma.dial.sample.MainKt
```

## Architecture

### Dial Component

The core component is in `library/src/commonMain/kotlin/Dial.kt`:

#### DialState

Manages dial state with:
- `degree`: How far the dial has turned from its start, 0 to sweepDegrees. Never a screen angle; only
  `startDegrees` and `absoluteDegree` are (0° = 12 o'clock). Keep all input relative.
- `degreeRange`: Internal allowed rotation range (0f..sweepDegrees)
- `startDegrees`: Visual starting position on screen (e.g., 180f for bottom)
- `interval`: Degree interval between snap points (0f = continuous rotation, 15f = snap every 15°)
- `value`: Normalized 0-1 value based on position within `degreeRange`
- `mappedValue`: `value` mapped to `valueRange` (custom min/max range). Settable. Set before a `Dial` has
  composed, it waits in `pendingMappedValue` until `applyConfig` supplies the range and sweep
- `valueRange`: The range that `mappedValue` maps to (default `0f..1f`)
- `radiusMode`: Whether to calculate radius from WIDTH or HEIGHT
- `radius`: Calculated radius based on radiusMode
- `thumbSize`: Measured thumb size in pixels
- `absoluteDegree`: The actual angle on screen — `startDegrees + degree` for clockwise, `startDegrees - degree` for counterclockwise
- `clockwise`: When false, rotation is counterclockwise (default true)
- `enabled`: Whether the dial responds to drag input (set by Dial composable)
- `overshootDegrees`: Rendered overshoot offset when dragging beyond limits (decay-adjusted)
- `overshootDecay`: Controls how much the raw drag overshoot is dampened (default 0.5f)
- `overshootAnimationSpec`: Animation spec for snapping back after overshoot
- `onValueChange`: Callback invoked when degree changes
- `onDegreeChangeFinished`: Called when the user finishes dragging
- `animateTo(targetDegree, animationSpec)`: Suspend function to programmatically animate to a degree
- `animateToMappedValue(targetValue, animationSpec)`: The same, for a value in `valueRange`
- `calculateSnappedValue(value)`: Returns the nearest snap point for a given degree value

#### rememberDialState

Factory composable that creates and remembers a `DialState`. It only holds the dial's **position**;
all other configuration is passed to the `Dial` composable, which applies it onto the state in place.
This means changing config (interval, clockwise, valueRange, …) never recreates the state or resets
`degree`.

```kotlin
val state = rememberDialState(initialDegree = 0f)  // or initialMappedValue = 21f, in valueRange units

// Config lives on Dial, which writes it into `state` and owns `state.degree`:
Dial(
    state = state,
    startDegrees = 180f,
    sweepDegrees = 275f,
    interval = 15f,           // 0 = continuous
    valueRange = 0f..100f,
    onDegreeChange = { /* optional notification; drag already wrote state.degree */ },
)

// Read it back anywhere:
Text("${state.mappedValue.roundToInt()}")
```

The state-based `Dial` overloads accept all the same configuration parameters as the stateless
`Dial` (`startDegrees`, `sweepDegrees`, `interval`, `steps`, `layout`, `valueRange`, `clockwise`,
`enabled`, `overshootDecay`, `overshootAnimationSpec`, `onDegreeChange`, `onDegreeChangeFinished`),
plus `colors` or `thumb`/`track`. `state` defaults to `rememberDialState()`, so it can be omitted.

#### Dial Composable

Four overloaded variants:

1. **Simple variant** - Uses default thumb/track with color customization:
   ```kotlin
   Dial(
       degree = degree,
       onDegreeChange = { degree = it },
       modifier = Modifier.size(200.dp),
       startDegrees = 180f,
       sweepDegrees = 275f,
       interval = 15f,           // or use steps = N
       steps = 0,
       valueRange = 0f..1f,
       clockwise = true,
       enabled = true,
       overshootDecay = 0.5f,
       overshootAnimationSpec = spring(),
       colors = DialColors.default(),
   )
   ```

2. **Custom variant** - Full customization via thumb and track composables:
   ```kotlin
   Dial(
       degree = degree,
       onDegreeChange = { degree = it },
       modifier = Modifier.size(200.dp),
       startDegrees = 180f,
       sweepDegrees = 275f,
       interval = 15f,
       steps = 0,
       valueRange = 0f..1f,
       clockwise = true,
       enabled = true,
       overshootDecay = 0.5f,
       overshootAnimationSpec = spring(),
       thumb = { state -> CustomThumb(state) },
       track = { state -> CustomTrack(state) },
   )
   ```

3. **State-based simple variant** - Takes externally managed `DialState`:
   ```kotlin
   Dial(
       state = state,
       modifier = Modifier.size(200.dp),
       enabled = true,
       colors = DialColors.default(),
   )
   ```

4. **State-based custom variant** - Takes externally managed `DialState` with full customization:
   ```kotlin
   Dial(
       state = state,
       modifier = Modifier.size(200.dp),
       enabled = true,
       thumb = { state -> CustomThumb(state) },
       track = { state -> CustomTrack(state) },
   )
   ```

All variants also accept `interactionSource: MutableInteractionSource`.

#### DialColors

Color customization class for the simple Dial variant:

```kotlin
DialColors.default(
    inactiveTrackColor = Zinc700,    // Background track color
    activeTrackColor = Lime500,       // Filled/active track color
    thumbColor = Zinc950,             // Thumb fill color
    thumbStrokeColor = Lime400,       // Thumb border color
    inactiveTickColor = Zinc700,      // Tick marks (inactive)
    activeTickColor = Lime300,        // Tick marks (active/filled)
)
```

### Default Track Features

The default track supports advanced features:

- **Multi-ring display**: When `sweepDegrees` exceeds 360°, the track displays multiple overlapping rings
- **Ring animations**:
  - Completed rings scale outward with spring animation
  - Completed rings fade with decreasing alpha
  - New rings animate their stroke width in/out when appearing/disappearing
- **Tick marks**: When `interval > 0`, tick marks are drawn along the track
  - Each ring has its own set of ticks
  - Ticks respect the actual range (stop at sweepDegrees boundary)
  - Active/inactive colors based on current degree position
- **Overshoot animation**: The active arc visually extends/contracts when dragging beyond limits

Animation constants (in Dial.kt):
```kotlin
private const val RING_ALPHA_DECAY = 0.4f      // Alpha decrease per ring layer
private const val RING_SCALE_INCREMENT = 0.15f  // Scale increase per ring layer
```

### Default Thumb

Simple circle with stroke, sized at 24.dp with a 16.dp inner circle. On desktop, displays a hand pointer cursor on hover.

### Interaction Model

- Drag gestures calculate angle from touch position relative to dial center
- Handles wrap-around at 0/360 degree boundary
- Supports overshoot tracking when dragging beyond limits (with decay and spring-back animation)
- Thumb positioned along circular path using graphicsLayer translation
- Touch sensor automatically matches thumb size
- Hoverable with hand pointer cursor on desktop

### Draw Utilities

#### DrawArc — `library/src/commonMain/kotlin/DrawArc.kt`

`DrawScope` extensions for drawing stroke arcs where 0° = 12 o'clock:

```kotlin
// Solid color
drawArc(
    color = Lime500,
    startAngle = 180f,
    sweepAngle = 275f,
    radius = state.radius,       // outer edge of stroke
    strokeWidth = 8.dp,
    strokeCap = StrokeCap.Round,
)

// Gradient brush
drawArc(
    brush = linearGradient(...),
    startAngle = 180f,
    sweepAngle = 275f,
    radius = state.radius,
    strokeWidth = 8.dp,
)
```

The `radius` parameter defines the **outer edge** of the stroke. The arc is automatically inset by `strokeWidth / 2`.

#### DrawEveryInterval — `library/src/commonMain/kotlin/DrawEveryInterval.kt`

`DrawScope` extension for rendering content at regular angular intervals along an arc. Single
overload — `interval` is the only required parameter:

```kotlin
drawEveryInterval(
    interval = 15f,                // required: degrees between positions
    startDegrees = 180f,           // default 0f
    sweepDegrees = 275f,           // default 360f (full circle)
    center = state.center,         // default = DrawScope center
    radius = state.radius,         // default = minOf(center.x, center.y)
    currentDegree = state.degree,  // default null = all inactive
    orientation = IntervalOrientation.PositionAndRotate,  // default
) { data ->
    // PositionAndRotate: origin is at the interval position, +y points inward — draw at Offset.Zero
}
```

**`orientation: IntervalOrientation` (default `PositionAndRotate`)** controls how the canvas is
transformed at each interval before `onDraw` runs. Three values:

- **`PositionAndRotate`** (default): the origin is moved to each interval's `position` and rotated by
  its tangent angle, so `+y` points radially inward toward the center. Draw relative to `Offset.Zero`,
  ignoring `data.position`:

  ```kotlin
  drawEveryInterval(interval = 15f) { data ->
      drawLine(
          color = tickColor,
          start = Offset.Zero,
          end = Offset(0f, tickLength),  // +y = inward
          strokeWidth = strokeWidth,
          cap = StrokeCap.Round,
      )
  }
  ```

- **`PositionOnly`**: the origin is moved to the interval's `position` but the axes stay
  screen-aligned (no rotation). Still draw at `Offset.Zero`, but content stays upright wherever it
  sits on the arc — use this for readable labels that shouldn't tilt with the arc.

- **`None`**: no transform is applied. Use when you compute your own polar geometry from
  `data.intervalDegree` (like `createTubePath`) rather than drawing relative to the interval
  position. Then use `data.position` / `data.rotationAngle` yourself.

The old `autoOrient: Boolean` parameter has been replaced by `orientation`
(`autoOrient = true` → `PositionAndRotate`, `autoOrient = false` → `None`).

#### DialInterval — `library/src/commonMain/kotlin/DialInterval.kt`

Composable for placing content at interval positions (useful for labels around the dial):

```kotlin
// With DialState
DialInterval(
    state = state,
    interval = 15f,
    currentDegree = state.degree,
    orientation = IntervalOrientation.PositionOnly,  // keep labels upright
) { data ->
    Text("${data.intervalDegree.toInt()}°")
}

// With explicit parameters
DialInterval(
    startDegrees = 180f,
    sweepDegrees = 275f,
    radius = state.radius,      // null = use layout width
    interval = 15f,
    currentDegree = state.degree,
) { data ->
    Text("${data.intervalDegree.toInt()}°")
}
```

`DialInterval` takes the same `orientation: IntervalOrientation` parameter as `drawEveryInterval`
(default `PositionAndRotate`): `PositionOnly` keeps content upright, `None` leaves placement to you
via `data.position`.

#### IntervalData

Data class provided to each interval callback:
- `index`: 0-based interval index
- `position`: Pixel position on the arc
- `rotationAngle`: Tangent angle in degrees at this position (useful for aligning content to the arc direction)
- `intervalDegree`: Degree value at this interval (in 0..sweepDegrees space)
- `inActiveRange`: Whether this interval is within the active/selected range
- `progress`: Normalized 0-1 progress of this interval within the total range

#### TubePath — `library/src/commonMain/kotlin/TubePath.kt`

Creates filled tube-shaped paths along circular arcs:

```kotlin
val path = createTubePath(
    center = Offset(cx, cy),
    radius = 100f,
    startAngleDegrees = 180f,      // 0° = 12 o'clock (same convention as drawArc/drawEveryInterval)
    sweepAngleDegrees = 275f,
    tubeRadius = 12f,              // half the tube thickness
    cornerRadius = RoundedCornerShape(percent = 50),  // default: full capsule ends
    density = this,                // DrawScope implements Density; use LocalDensity.current in Composable scope
    steps = 64,                    // sample resolution
)
drawPath(path, color = Lime500)
```

Corner mapping for `cornerRadius: RoundedCornerShape`:
- `topStart` = start-outer corner
- `topEnd` = end-outer corner
- `bottomEnd` = end-inner corner
- `bottomStart` = start-inner corner

## Colors

**IMPORTANT**: Always use colors from `library/src/commonMain/kotlin/Colors.kt`. This file contains a complete Tailwind CSS color palette with all colors marked as `internal` (library-only).

- All color values and swatch objects (Slate, Gray, Zinc, Neutral, Stone, Red, Orange, Amber, Yellow, Lime, Green, Emerald, Teal, Cyan, Sky, Blue, Indigo, Violet, Purple, Fuchsia, Pink, Rose) are available within the library
- Basic colors: `Black`, `White`, `Transparent`
- **Never use `Color.Red`, `Color.Blue`, etc. from Compose** - always use the internal colors (e.g., `Red500`, `Blue500`)
- **Never define custom hex colors** - find the closest match in the Tailwind palette

## Recordings Module

The `:recordings` module generates looping WebM animations for the docs site. It is JVM-only and lives in `recordings/`.

### How it works

Animations are rendered frame-by-frame using Compose's `ImageComposeScene` (off-screen rendering), then encoded to WebM via FFmpeg. Each animation is a class that extends `AnimationDefinition` and defines:

- `name` — output filename (without `.webm`)
- `durationMs`, `fps`, `width`, `height` — render settings
- `Content` — a `@Composable` that defines the UI (dial + styling)
- `onUpdate(scene, frameIndex, frameTimeMs, progress)` — called each frame; sends synthetic pointer events via `scene.sendPointerEventOnArc()` to simulate drag gestures, or updates class-level `mutableStateOf` directly for programmatic animations

**Pointer event convention:** `sendPointerEventOnArc(eventType, angleDeg, ...)` uses clock convention — `0° = 12 o'clock`, `90° = 3 o'clock`, `180° = 6 o'clock`, `270° = 9 o'clock`. To simulate a drag across a dial with `startDegrees=225, sweepDegrees=275`, press at clock angle `225.0`, move to `225.0 + 275.0 = 500.0`, release.

**Color scheme:** All recordings use `Lime500`/`Lime400`/`Lime300` on `Neutral950` background. Colors are defined in `recordings/.../Colors.kt` (the library's Colors.kt is `internal` and cannot be used from this module).

### Running

```bash
# Preview all animations in a desktop window (with live reload per animation)
./gradlew :recordings:run

# Record all animations to docs/public/
./gradlew :recordings:run --args="record"

# Hot reload during development
./gradlew :recordings:hotRunJvm --auto -PmainClass=com.sinasamaki.chroma.dial.recordings.MainKt
```

The preview window also has a "Record All" button that triggers recording without leaving the app.

### Output

WebM files are saved to `docs/public/` (relative to the `:recordings` module working directory, i.e. `../docs/public`). Files are served at the root URL by Astro — a file at `docs/public/hero.webm` is available at `/hero.webm`.

### Adding a new animation

1. Create a new file in `recordings/src/jvmMain/kotlin/com/sinasamaki/chroma/dial/recordings/`, e.g. `MyAnimation.kt`
2. Extend `AnimationDefinition`, set `name`, `durationMs`, `Content`, and implement `onUpdate`
3. Add `recorder(MyAnimation(), outputDir)` to `RecordAll.kt`
4. Add `AnimPreview("my_name") { Previewer(definition = { MyAnimation() }) }` to `PreviewWindow.kt`
5. In the docs, recordings are the fallback for a live demo (see "Live demos in the docs" below), so
   add a live demo with this recording inside, not a bare `<video>`. **Use an explicit `</video>`
   close tag**: `<video ... />` is NOT self-closing in HTML and swallows everything after it.

### Current animations

| File | Output | Doc page |
|------|--------|----------|
| `HeroAnimation.kt` | `hero.webm` | `index.mdx` (homepage hero) |
| `BentoDefaultDialAnimation.kt` | `bento_default.webm` | not used (bento cards are live presets now) |
| `BentoDrawUtilitiesAnimation.kt` | `bento_draw_utilities.webm` | not used (bento cards are live presets now) |
| `BentoOvershootAnimation.kt` | `bento_overshoot.webm` | not used (bento cards are live presets now) |
| `IntroArcConfigAnimation.kt` | `intro_arc_config.webm` | `guides/introduction.md` — Arc Configuration |
| `IntroMultiRingAnimation.kt` | `intro_multi_ring.webm` | `guides/introduction.md` — Default Track Features |
| `BasicArcShapeAnimation.kt` | `basics_arc_shape.webm` | `components/dial-basics.md` — Shaping the arc |
| `BasicSnappingAnimation.kt` | `basics_snapping.webm` | `components/dial-basics.md` — Snapping |
| `BasicMappedValueAnimation.kt` | `basics_mapped_value.webm` | `components/dial-basics.md` — Reading the value |
| `BasicCounterclockwiseAnimation.kt` | `basics_counterclockwise.webm` | `components/dial-basics.md` — Counterclockwise |
| `DialColorsAnimation.kt` | `dial_colors.webm` | `components/dial-colors.md` |
| `CustomInvisibleThumbAnimation.kt` | `custom_invisible_thumb.webm` | `components/customization.md` — Invisible thumb |
| `CustomOvershootAnimation.kt` | `custom_overshoot.webm` | `components/customization.md` — Reacting to overshoot |
| `CustomTickMarksAnimation.kt` | `custom_tick_marks.webm` | `components/customization.md` — Tick marks |
| `CustomGradientAnimation.kt` | `custom_gradient.webm` | `components/customization.md` — Gradient arc dial |
| `BasicProgrammaticAnimation.kt` | `basics_programmatic.webm` | `components/state-based-api.md` + `common-patterns.md` |
| `BasicFullCircleAnimation.kt` | `basics_full_circle.webm` | `components/common-patterns.md` — Full Circle |
| `BasicSemiCircleAnimation.kt` | `basics_semi_circle.webm` | `components/common-patterns.md` — Semi-Circle |
| `BasicSteppedAnimation.kt` | `basics_stepped.webm` | `components/common-patterns.md` — Stepped Selector |
| `BasicMultiRotationAnimation.kt` | `basics_multi_rotation.webm` | `components/common-patterns.md` — Multi-Rotation |
| `StateOvershootAnimation.kt` | `state_overshoot.webm` | `components/overshoot.md` |
| `InputInteractionAnimation.kt` | `input_interaction.webm` | `components/responding-to-input.md` |
| `LayoutGaugeAnimation.kt` | `layout_gauge.webm` | `reference/dial-layout.md` — Bottom-anchored gauge |
| `FlingAnimation.kt` | `fling.webm` | `components/fling.md` |
| `LoopAnimation.kt` | `basics_loop.webm` | `components/loop.md` |
| `PresetAnimations.kt` | `preset_material.webm`, `preset_progress_gauge.webm`, `preset_tube.webm` | `components/ready-made-dials.md`, and fallbacks for the live bento cards in `index.mdx` |
| `HeroRingsAnimation.kt` | `hero_rings.webm` | Fallback for the live hero in `Hero.astro` |

Every recording used in a docs page is now the fallback for a live demo of the same name.

### Infrastructure files

| File | Purpose |
|------|---------|
| `AnimationDefinition.kt` | Base class + `sendPointerEventOnArc` + `runFrameLoop` |
| `RecordAnimation.kt` | `recorder()`, `encodeToWebM()`, `easeInOut()`, `lerp()` |
| `Previewer.kt` | Live-looping frame previewer composable with reload button |
| `PreviewWindow.kt` | Desktop preview window + "Record All" button |
| `RecordAll.kt` | Orchestrator: calls `recorder()` for every animation |
| `Colors.kt` | Tailwind color subset (Lime, Zinc, Neutral, Gray, Red) |
| `main.kt` | Entry point: `record` arg → record all, else → preview window |

## Fling

`Dial(fling = DialFling.Default)` (off by default, `null`). The drag's angular velocity is tracked
with `VelocityTracker1D` on `draggingAngle`; on release `DialState.release()` runs a bounded
`animateDecay` on `flingAnimatable` and, if it hits a bound, feeds the remaining velocity into
`overshootAnimatable` as `initialVelocity`. `animateTo`, fling and a new drag share a `MutatorMutex`
so each interrupts the previous one. Tests: `library/src/jvmTest/kotlin/DialFlingTest.kt`.

## Loop

`Dial(loop = true)` (off by default). `DialState.wrap()` keeps `degree` in `0 until sweepDegrees`;
drag wraps instead of overshooting (velocity is tracked on an unwrapped `trackedAngle`), fling runs
an unbounded decay and wraps each frame, `calculateSnappedValue` treats the end as the 0 detent, and
`animateTo` takes the shorter way. Tests: `library/src/jvmTest/kotlin/DialLoopTest.kt`. Sample:
`LoopDial.kt`. Docs: `components/loop.md`. Presets have partial sweeps, so they don't take `loop`.

## Ready-made dials

`MaterialDial.kt`, `ProgressGaugeDial.kt`, `TubeDial.kt` in the library. Material and
ProgressGauge are ported from the samples of the same name; `TubeDial` (formerly `TemperatureDial`)
was ported from the old thermostat sample, and the `TubeDial.kt` sample now uses the preset itself. The founder decides which dials become presets; do not add more without
asking. Docs: `components/ready-made-dials.md`.

## Web Module (Compose for Web docs visuals)

`:web` is a Kotlin/JS (`js(IR)`) app that mounts live Compose visuals into the docs site. `Main.kt` finds
every element with `data-chromadial="<name>"` and mounts the matching composable from `visuals`
with `ComposeViewport`, then dispatches a `chromadial-ready` window event (detail = name).

```bash
./gradlew :web:syncDocs   # build and copy into docs/public/web (gitignored)
```

The deploy-docs workflow runs this before the Astro build. The hero (`HeroVisual.kt`) is five real
`Dial`s with fling, drawn through a `DampingRatioMediumBouncy` spring (drag, fling and the idle
drift all write a target degree; the controlled `Dial` shows the sprung value). Nothing shows until
a visual reports ready, then it fades in. The loader in `Hero.astro` plays each visual's recording
instead (`video[data-src]`, `preload="none"`, so it is only downloaded on failure) if the browser
lacks WebAssembly, the bundle fails to load, or nothing is ready within 15s. The hero's recording is
`hero_rings.webm` (`HeroRingsAnimation.kt`, a seamless 12s loop, density 1). The Compose canvas clears to opaque white on the web, so visuals paint the page's
`body` background themselves (`rememberPageBackground()`), which follows light and dark mode. The
canvas uses `touch-action: pan-y` so vertical swipes still scroll the page on phones.

**WebKit resize bug (Compose 1.9.3, still present less often in 1.12.2):** after a burst of window
`resize` events, Compose's canvas keeps clearing but stops drawing every shape, permanently. It is
triggered by Compose's own window `resize` listener, not by the canvas changing size. Workaround,
opt-in per host with `data-fixed-size`: the host is sized once to the screen and never resized,
`Main.kt` drops `resize` listeners registered from the bundle until that visual reports ready, and the
visual reads its visible area from the host's parent each frame (`rememberVisibleSize`). Test with
rapid `setViewportSize` calls in Playwright WebKit before removing any of this.

**Why Kotlin/JS, not Wasm:** the `wasmJs` build broke in Safari 27.2 (system WebKit on macOS 27.2):
Skia's `makeLinearGradient` and `makeBlur` returned null, Skiko threw "Can't wrap nullptr" every
frame and every canvas stayed white. Compose 1.12.2 didn't fix it. The same code built as Kotlin/JS
draws fine there (so do the UI Recipes in `~/projects/web-demos`, which are JS too). Playwright's
WebKit 26 doesn't reproduce it; test with a WKWebView harness. `js("...")` code is parsed as ES5
by the Kotlin/JS compiler: no `let`/`const`, and wrap statements in an IIFE. The loader in
`Hero.astro` still treats any uncaught error from the bundle as a crash and swaps every visual to its
recording (they share one runtime), ignoring later ready signals.

The home page bento cards are live `MaterialDial`, `ProgressGaugeDial` and `TubeDial`
(`PresetVisuals.kt`), each in a `.live-visual` wrapper with its preset webm as the failure fallback. Each dial fills its card minus a 16dp inset. They use `data-fixed-size` too, a fixed 800px host clipped to the card, and run a gentle demo
motion that pauses for 4s after any interaction.

To add a visual: write a composable, register it in `visuals` (`Main.kt`) and put a host on the
page. The loader (`docs/src/components/LiveVisuals.astro`, included on every page by the
`PageFrame` override) loads the bundle once. `Main.kt` mounts each host lazily, when it comes within
400px of the viewport, and keeps Compose off window resize events for the whole page.

**Docs banner:** every docs page has a live banner across the top (`PageFrame.astro`), from the
sidebar's left edge to the table of contents' right edge, under a header that stays transparent
until the banner has scrolled under it. The sidebar and table of contents start below the banner
and pin under the header (`--sidebar-top` and `data-nav-solid`, set by the script in
`PageFrame.astro`). `BannerVisual` (`Banners.kt`) picks a row of dials by the page id passed as
`data-topic`; a new docs page needs an entry in `bannerItems` or it gets the default row. Each topic
lists two or three pieces (a dial, a dial with a code or log card, or a card alone); dials grow to
fill the width up to the banner's height, and pieces drop from the ends when dials would go under
200dp. Code cards (`Mono.kt`) use JetBrains Mono, subset in `web/src/jsMain/resources/fonts`.

In the docs, a live demo goes after its section's first paragraph, never straight under a heading
or at the top of a page: its band's lines are dividers and look broken next to another line.

**Live demos in the docs:** the demos inside docs pages are live Compose (`InlineDemos.kt`), each
named after the recording it replaces, which stays inside as the fallback:

```html
<div class="live-demo live-visual">
  <video data-src="/basics_loop.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="basics-loop" data-fixed-size></div></div>
</div>
```

Add `wide` (for a 1200×340 row) or `half` (2:1) to the class for non-square demos. Demos move on
their own through `IdleMotion` (`Stage.kt`) until touched, and stop while offscreen, hovered,
dragged or flung. Sizes come from a `ResizeObserver` on the clip (`rememberVisibleSize`), not a
per-frame poll, so Compose stays idle when nothing moves.

## Docs snippets, llms.txt and the skill

- Every docs example is a complete file: imports, a `@Composable` function, and a size on every `Dial`.
  Fold the imports with ```` ```kotlin collapse={1-N} ````, where N is the number of imports. Only API
  signatures are left as fragments.
- Never use the library's palette names (`Lime500`, …) in docs, the README or the skill: they're
  `internal`. Use `Color(0xFF…)` with the hex value from `Colors.kt`.
- `docs/src/llms.ts` serves `/llms.txt`, `/llms-full.txt` and every page as `<slug>.md`. It lists the pages
  in `docs/src/sidebar.mjs`, so a page must be there to be included.
- `skills/chromadial/SKILL.md` is the skill for people using the library. Update it when the API changes.
- A release bumps the version in `library/build.gradle.kts`, `README.md` and `guides/installation.md`.

## Sample App

Sample implementations are in individual files under `sample/src/commonMain/kotlin/`:

- **FlingDial** (`FlingDial.kt`): Four-turn dial with fling and snapping
- **LoopDial** (`LoopDial.kt`): 12-step full circle with `loop = true`, wraps at the seam
- **DefaultDial** (`DefaultDial.kt`): Basic dial with default styling
- **TickedDial** (`TickedDial.kt`): Dial with interval ticks (interval = 15f)
- **Over360Dial** (`Over360Dial.kt`): Dial with sweepDegrees > 360 demonstrating multi-ring animation
- **MaterialDial** (`MaterialDial.kt`): Custom styled dial with pill-shaped thumb
- **GradientDial** (`GradientDial.kt`): Dial with gradient arc track
- **ProgressGaugeDial** (`ProgressGaugeDial.kt`): Semi-circle arc with custom tick rendering
- **CameraModeDial** (`CameraModeDial.kt`): Dial with labeled interval positions
- **TimerDial** (`TimerDial.kt`): Multi-rotation timer with ring overflow display
- **AngleIndicatorDial** (`AngleIndicatorDial.kt`): Shows current angle with visual indicator
- **NutritionGoalDial** (`NutritionGoalDial.kt`): Nested semi-circle dials
- **TubeDialSample** (`TubeDial.kt`): The ready-made `TubeDial` with one, two and four glow colors (volume, brightness, thermostat)
- **CoffeeGrindSettingDial** (`CoffeeGrindSettingDial.kt`): Coffee grind setting selector
- **VoiceRecorderDial** (`VoiceRecorderDial.kt`): Voice recorder control dial
- **MinimalClock** (`MinimalClock.kt`): Clock-style dial with hour/minute rings
- **AmPmShadowClock** (`AmPmShadowClock.kt`): Clock with AM/PM toggle dial
