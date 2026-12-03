package baron.recentFiles

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import baron.completion.lookup.LookupSelection

class RecentFiles : LookupSelection(RECENT_ROWS) {
    var shown by mutableStateOf(false)
        private set
    var typed by mutableStateOf("")
        private set

    fun open(size: Int, skipCurrent: Boolean) {
        shown = true
        type("")
        if (skipCurrent && size > 1) move(1, size)
    }

    fun type(text: String) {
        typed = text
        reset()
    }

    fun close() {
        shown = false
    }

    companion object {
        const val RECENT_ROWS = 15
    }
}
