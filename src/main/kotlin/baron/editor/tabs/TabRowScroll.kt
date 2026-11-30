package baron.editor.tabs

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job

class TabRowScroll {
    var offset by mutableFloatStateOf(0f)
    var target = 0f
    var max = 0f
    var animation: Job? = null
    var revealed: Pair<Int, Int>? = null
}
