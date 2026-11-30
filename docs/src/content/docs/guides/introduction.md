---
title: Introduction
description: What ChromaDial is and how a dial works.
---

Knobs are everywhere on physical things: the volume on a stereo, the mode dial on a camera, the thermostat on the wall. ChromaDial brings that control to Compose Multiplatform. You get a thumb that the user drags around an arc, and a value you read back.

It works on Android, iOS, desktop (JVM) and the web (experimental).

## Degrees

A dial works in degrees. `0f` points straight up, at 12 o'clock, and degrees grow clockwise, so `90f` is 3 o'clock. Two parameters shape the arc:

<div class="live-demo live-visual">
  <video data-src="/intro_arc_config.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="intro-arc-config" data-fixed-size></div></div>
</div>

`startDegrees` is where the arc begins on screen. `sweepDegrees` is how far it goes from there. A sweep larger than 360 turns the dial into a multi-turn control, like a timer that winds several times around.

## Reading the value

The raw position is `degree`, from `0f` to `sweepDegrees`. Most of the time you want one of the two readings built on top of it: `value` runs from `0f` to `1f` across the sweep, and `mappedValue` rescales that into any `valueRange` you choose, like `16f..28f` for a thermostat.

## Holding the state

The simplest `Dial` is controlled: you pass `degree` in and store what comes back from `onDegreeChange`. When you want to read the value elsewhere or move the dial from code, hold a `DialState` with `rememberDialState()` instead. The [State-based API](/components/state-based-api/) page covers that.

## Styling it

There are three levels, and you can stop at whichever one is enough. The [ready-made dials](/components/ready-made-dials/) are finished designs you drop in. `DialColors` recolors the default thumb and track. And when you want a different shape entirely, `thumb` and `track` take any composable, with [drawing helpers](/components/customization/) for ticks and labels along the arc.

The default track already does a fair amount on its own. It draws tick marks when the dial snaps, stretches at the ends when you drag past them, and on a multi-turn dial it stacks each finished turn as a ring that grows and fades outward:

<div class="live-demo live-visual">
  <video data-src="/intro_multi_ring.webm" muted loop playsinline preload="none"></video>
  <div class="live-clip"><div class="live-host" data-chromadial="intro-multi-ring" data-fixed-size></div></div>
</div>

## Layout

By default the dial is a circle centered in its bounds. `DialLayout` changes where the center sits and what the radius is measured against, which is how the same component becomes a semicircle or a gauge pinned to the bottom edge. See [DialLayout](/reference/dial-layout/).
