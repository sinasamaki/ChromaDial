# ChromaDial

![Maven Central Version](https://img.shields.io/maven-central/v/com.sinasamaki/chroma-dial)

Customizable circular dials and knobs for Compose Multiplatform. Works on Android, iOS, desktop (JVM) and the web (experimental).

**[Documentation](https://chromadial.sinasamaki.com)**

## Installation

Add the dependency to your `build.gradle.kts`. In a multiplatform project, it goes in `commonMain.dependencies`:

```kotlin
implementation("com.sinasamaki:chroma-dial:1.0.0-Alpha12")
```

## Usage

Hold a `DialState`, give the dial a range, and read the value back from `mappedValue`:

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.rememberDialState
import kotlin.math.roundToInt

@Composable
fun Thermostat() {
    val state = rememberDialState(initialMappedValue = 21f)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Dial(
            state = state,
            modifier = Modifier.size(200.dp),
            startDegrees = 225f,    // starts at about 7:30
            sweepDegrees = 270f,    // and turns three quarters of the way around
            steps = 12,             // one step per degree Celsius
            valueRange = 16f..28f,
        )
        Text("${state.mappedValue.roundToInt()}°C")
    }
}
```

If you'd rather own the position yourself, pass `degree` and store what comes back:

```kotlin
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
fun SimpleDial() {
    var degree by remember { mutableFloatStateOf(0f) }

    Dial(
        degree = degree,
        onDegreeChange = { degree = it },
        modifier = Modifier.size(200.dp),
    )
}
```

`degree` is how far the dial has turned from its start, from `0f` to `sweepDegrees`. Only `startDegrees` is a screen angle: `0f` is 12 o'clock and `90f` is 3 o'clock.

## Ready-made dials

`MaterialDial`, `ProgressGaugeDial` and `TubeDial` are finished designs that work the same way:

```kotlin
import androidx.compose.runtime.Composable
import com.sinasamaki.chroma.dial.TubeDial
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun VolumeDial() {
    TubeDial(
        state = rememberDialState(initialMappedValue = 40f),   // 0 to 100 by default
        label = "Volume",
    )
}
```

To draw your own, pass a `thumb` and a `track`. See [Custom Thumb & Track](https://chromadial.sinasamaki.com/components/customization/).

## Using it with an AI agent

- [llms.txt](https://chromadial.sinasamaki.com/llms.txt) is an index of the docs, and [llms-full.txt](https://chromadial.sinasamaki.com/llms-full.txt) is all of them in one file.
- A [skill](skills/chromadial/SKILL.md) teaches agents which API to pick and what to watch out for: `npx skills add sinasamaki/ChromaDial`

## License

[Apache 2.0](LICENSE)
