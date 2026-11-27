import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sinasamaki.chroma.dial.Dial
import com.sinasamaki.chroma.dial.DialColors
import com.sinasamaki.chroma.dial.DialFling
import com.sinasamaki.chroma.dial.rememberDialState

/** A full turn that wraps around: 11 → 0 → 1, no wall at the top. */
@Composable
fun LoopDial() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(
            "Loop",
            color = White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        val state = rememberDialState()
        Box(contentAlignment = Alignment.Center) {
            Dial(
                state = state,
                modifier = Modifier.size(200.dp),
                sweepDegrees = 360f,
                steps = 12,
                fling = DialFling.Default,
                loop = true,
                // No active arc: on a loop, the fill would jump from full to empty at the seam.
                colors = DialColors.default(activeTrackColor = Zinc700, activeTickColor = Zinc700),
            )
            Text(
                "${(state.degree / 30f).toInt()}",
                color = White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
