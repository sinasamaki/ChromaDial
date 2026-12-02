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
import com.sinasamaki.chroma.dial.DialFling
import com.sinasamaki.chroma.dial.rememberDialState

@Composable
fun FlingDial() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(
            "Fling",
            color = White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        val state = rememberDialState(initialDegree = 90f)
        Box(contentAlignment = Alignment.Center) {
            Dial(
                state = state,
                modifier = Modifier.size(200.dp),
                sweepDegrees = 360f * 4,
                interval = 15f,
                fling = DialFling.Default,
            )
            Text(
                "${state.degree.toInt()}°",
                color = if (state.isFlinging) Lime400 else White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
