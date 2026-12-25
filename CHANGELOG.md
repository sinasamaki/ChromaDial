# Changelog

All notable changes to ChromaDial are documented in this file.

While in the `1.0.0-Alpha` series the public API is not yet stable — breaking changes may land in
any Alpha release. Migration notes are called out per entry.

## [Unreleased]

### Breaking changes

- **`TemperatureDial` is now `TubeDial`.** It's the same glass tube and glow, renamed so it reads
  as a general-purpose dial (volume, brightness, speed, temperature…). No deprecated alias.
  - `TemperatureDial` → `TubeDial`, `TemperatureDialColors` → `TubeDialColors`.
  - The `cold`, `cool`, `warm` and `hot` colors are replaced by `glowColors: List<Color>` (one or
    more, must not be empty). The glow now blends smoothly between evenly spaced stops along the
    value instead of jumping at fixed thresholds. The default list (`Lime500`, `Yellow400`,
    `Orange400`, `Red600`) keeps the old look.
  - `valueRange` now defaults to `0f..100f` (was `10f..40f`), and `valueText` to the rounded value
    with no unit (was the value in °C). **To keep the thermostat, pass
    `valueRange = 10f..40f, valueText = { "${it.mappedValue.roundToInt()}°C" }`.**

### Added

- **Work in values instead of degrees.** `rememberDialState(initialMappedValue = 21f)` starts a dial at
  a value in its `valueRange`, `DialState.mappedValue` can now be set, and
  `DialState.animateToMappedValue(21f)` animates there. The state picks up the range and sweep from the
  dial it's used with, ready-made dials included. Values are clamped to the range.
- **An agent skill** in `skills/chromadial`. Install it with `npx skills add sinasamaki/ChromaDial`.

### Docs

- Full KDoc for every `Dial` overload and `DialState`, including what `degree` is relative to.
- Every example is now a complete file with its imports, a size, and no colors internal to the library.
- The docs are also published as plain text: `/llms.txt`, `/llms-full.txt`, and every page at its own
  address ending in `.md`.
- Corrected what `steps` does: `steps = 12` is 12 equal steps, so 13 positions on a dial that doesn't
  loop. The behavior hasn't changed.

## [1.0.0-Alpha12] — 2026-12-02

### Added

- **Fling.** New `fling: DialFling?` parameter on every `Dial` overload, `null` (off) by default.
  After a quick release the dial keeps turning and decays; with `interval`/`steps` it snaps to each
  point as it passes. Leftover speed at either end is carried into the overshoot spring, so faster
  flings push further past the end. `DialFling.Default`, `DialFling.friction(f)`, or
  `DialFling(decay, velocityThreshold)`. New `DialState.isFlinging` and `DialState.fling`.
  With a fling, `onDegreeChangeFinished` fires once the dial settles; without one, timing is
  unchanged.
- **Loop.** New `loop: Boolean` parameter on every `Dial` overload, `false` by default. For sweeps
  whose start and end look the same (360°, or whole turns), turning past the end carries on from the
  start and back, with no overshoot wall. `degree` stays in `0 until sweepDegrees`, the end and start
  count as one snap point, fling keeps spinning across the seam, and `animateTo` takes the shorter way
  around. New `DialState.loop`.
- **Kotlin/JS target.** The library now also publishes a `js(IR)` (browser) variant next to
  `wasmJs`, so it works in Compose for Web apps built with Kotlin/JS.
- **Ready-made dials.** `MaterialDial`, `ProgressGaugeDial` and `TemperatureDial`, each with a
  matching `*Colors` class. Fixed geometry; take `state`, `valueRange`, `interval`, `enabled`,
  `fling`, callbacks and colors.

### Fixed

- A bouncy `animateTo` (a spring that overshoots) no longer pushes `degree` outside the dial's
  range mid-animation. Intermediate values are clamped, or wrapped when `loop` is on.

### Docs

- Docs pages open with live Compose banners, and the recorded videos are now live demos you can
  drag. The web visuals build with Kotlin/JS, which also fixes them showing white in Safari.

## [1.0.0-Alpha11] — 2026-08-26

### Breaking changes

- **`drawEveryInterval` reworked.**
  - The `DialState`-based overload was removed. There is now a single
    `DrawScope.drawEveryInterval(interval, startDegrees, sweepDegrees, center, radius, currentDegree,
    orientation, onDraw)` in which only `interval` is required (everything else defaults to a full
    360° circle centered in the `DrawScope`).
  - **Default drawing behavior changed.** The callback now runs with the canvas origin moved to each
    interval and rotated to the tangent, so you draw relative to `Offset.Zero` with `+y` pointing
    radially inward. Previously the callback received an untransformed `DrawScope` and you positioned
    content yourself via `data.position`. **To keep the previous behavior, pass
    `orientation = IntervalOrientation.None`.**
  - New `orientation: IntervalOrientation` parameter — `PositionAndRotate` (default) /
    `PositionOnly` / `None` (see **Added**).

- **`DialState` / `rememberDialState` restructured.** `rememberDialState` now takes only
  `initialDegree` and holds just the dial's *position*. All configuration (`interval`, `layout`,
  `valueRange`, `clockwise`, …) now lives on the `Dial` composable, which applies it onto the state
  in place. Changing configuration no longer recreates the state or resets `degree`.
  `DialState.degreeRange` is now a read-only `val`.

### Added

- **`IntervalOrientation` enum** for `drawEveryInterval` and `DialInterval`:
  - `PositionAndRotate` — origin moved to the interval and rotated to the tangent; draw relative to
    `Offset.Zero`, `+y` inward.
  - `PositionOnly` — origin moved to the interval but axes stay screen-aligned, so content stays
    upright anywhere on the arc (readable radial labels without manual counter-rotation).
  - `None` — untransformed; place content yourself via `IntervalData.position`.
- **`DialInterval` gained the `orientation` parameter** (default `PositionAndRotate`, matching its
  previous behavior — so this is additive for `DialInterval`).
- **`DefaultDialThumb` and `DefaultDialTrack` are now public** — the stock components can be reused
  or composed directly inside custom dials.
- New `UprightLabelsDial` sample demonstrating `PositionOnly`.

### Changed

- State-based `Dial` overloads now default `state = rememberDialState()`, so `state` can be omitted.
- `DialColors` extracted to its own file (`DialColors.kt`); API unchanged.
- Samples updated to the restructured state/configuration APIs.

### Fixed

- Corrected `degree` state handling so external configuration changes no longer clobber the current
  dial position.
- Assorted dial rendering and layout fixes.

### Docs

- Documentation revamped with recorded WebM animations across the introduction, basics,
  customization, and reference pages.
