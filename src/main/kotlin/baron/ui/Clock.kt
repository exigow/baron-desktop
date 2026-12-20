package baron.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import baron.util.Wait
import kotlinx.coroutines.delay
import java.time.Instant

@Composable
fun timeUntil(awaited: Instant?): Instant {
    val now by produceState(Instant.now(), awaited) {
        while (awaited != null && value.isBefore(awaited)) {
            delay(Wait.TICK)
            value = Instant.now()
        }
    }
    return now
}
