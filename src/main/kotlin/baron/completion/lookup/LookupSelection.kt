package baron.completion.lookup

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key

open class LookupSelection(private val rows: Int) {
    var selected by mutableIntStateOf(0)
        private set
    var list by mutableStateOf(LazyListState())
        private set

    fun move(by: Int, size: Int) =
        select((selected.coerceIn(0, size - 1) + by).mod(size))

    fun page(down: Boolean, size: Int) {
        val by = (minOf(size, rows) - 1).coerceAtLeast(1)
            .let { if (down) it else -it }
        val first = (list.firstVisibleItemIndex + by).coerceIn(0, (size - rows).coerceAtLeast(0))
        select((selected.coerceIn(0, size - 1) + by).coerceIn(0, size - 1), first)
    }

    fun navigate(key: Key, size: Int): Boolean {
        when (key) {
            Key.DirectionUp -> move(-1, size)
            Key.DirectionDown -> move(1, size)
            Key.PageUp -> page(down = false, size)
            Key.PageDown -> page(down = true, size)
            else -> return false
        }
        return true
    }

    protected fun reset() {
        selected = 0
        list = LazyListState()
    }

    private fun select(index: Int, first: Int = list.firstVisibleItemIndex) {
        selected = index
        val top = when {
            index < first -> index
            index >= first + rows -> index - rows + 1
            else -> first
        }
        if (top != list.firstVisibleItemIndex) list.requestScrollToItem(top)
    }
}
