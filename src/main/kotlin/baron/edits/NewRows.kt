package baron.edits

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class NewRows<T>(
    restored: List<T>,
    private val idOf: (T) -> Long
) {
    var rows by mutableStateOf(restored)
        private set

    fun create(row: (Long) -> T): T {
        val id = (rows.minOfOrNull(idOf) ?: 0L).coerceAtMost(0L) - 1
        return row(id).also { rows = rows + it }
    }

    fun discard(ids: Collection<Long>) {
        rows = rows.filterNot { idOf(it) in ids }
    }
}
