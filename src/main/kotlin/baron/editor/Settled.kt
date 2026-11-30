package baron.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import baron.editor.Settled.SETTLE_DELAY_MILLIS
import kotlinx.coroutines.delay

object Settled {
    const val SETTLE_DELAY_MILLIS = 300L
}

@Composable
fun <T> rememberSettled(value: T): State<T> {
    val settled = remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        delay(SETTLE_DELAY_MILLIS)
        settled.value = value
    }
    return settled
}
