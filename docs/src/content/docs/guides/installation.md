---
title: Installation
description: How to add ChromaDial to your Compose Multiplatform project.
---

ChromaDial is on Maven Central. Add it to your `build.gradle.kts`:

```kotlin
implementation("com.sinasamaki:chroma-dial:1.0.0-Alpha12")
```

In a multiplatform project, it goes in `commonMain.dependencies`. Everything lives in one package:

```kotlin
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialColors
import com.sinasamaki.chroma.dial.DialLayout
import com.sinasamaki.chroma.dial.rememberDialState
```

## About the colors in these docs

The examples use Tailwind color names like `Blue500` and `Zinc700`. ChromaDial uses that palette inside, but it doesn't export it, so define the ones you need or use your own:

```kotlin
val Blue500 = Color(0xFF2B7FFF)
val Zinc700 = Color(0xFF3F3F46)
```
