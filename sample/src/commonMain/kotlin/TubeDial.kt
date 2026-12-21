import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sinasamaki.chroma.dial.TubeDial
import com.sinasamaki.chroma.dial.TubeDialColors
import com.sinasamaki.chroma.dial.rememberDialState
import kotlin.math.roundToInt

/** The ready-made [TubeDial] with one, two and four glow colors. */
@Composable
fun TubeDialSample() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(
            "Tube",
            color = White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )

        // Two colors: a simple ramp.
        TubeDial(
            state = rememberDialState(initialDegree = 270f * 0.4f),
            label = "Volume",
            colors = TubeDialColors.default(glowColors = listOf(Cyan400, Violet500)),
        )

        // One color: a flat glow.
        TubeDial(
            state = rememberDialState(initialDegree = 270f * 0.7f),
            label = "Brightness",
            valueText = { "${it.mappedValue.roundToInt()}%" },
            colors = TubeDialColors.default(glowColors = listOf(Amber400)),
        )

        // The default four colors, as a thermostat.
        TubeDial(
            state = rememberDialState(initialDegree = 270f * 0.35f),
            valueRange = 10f..40f,
            label = "Living room",
            valueText = { "${it.mappedValue.roundToInt()}°C" },
        )
    }
}
