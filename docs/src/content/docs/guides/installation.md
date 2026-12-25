---
title: Installation
description: How to add ChromaDial to your Compose Multiplatform project.
---

ChromaDial is on Maven Central. Add it to your `build.gradle.kts`:

```kotlin
implementation("com.sinasamaki:chroma-dial:1.0.0-Alpha12")
```

In a multiplatform project, it goes in `commonMain.dependencies`. Everything lives in one package, `com.sinasamaki.chroma.dial`.

## About the examples

Every example in these docs is a complete file: its imports are folded away at the top, and the copy button includes them. Examples that show text or a button use Material 3, which ChromaDial doesn't need itself, so add it if you don't have it or swap in your own components.

## Working with an AI agent

These docs are also published as plain text: [llms.txt](/llms.txt) is a short index, and [llms-full.txt](/llms-full.txt) is every page in one file.

There's also a skill that teaches an agent which API to pick and what to watch out for. Install it in your project with:

```sh
npx skills add sinasamaki/ChromaDial
```
