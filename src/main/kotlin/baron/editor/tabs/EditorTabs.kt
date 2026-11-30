package baron.editor.tabs

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import baron.editor.undo.UndoHistory

class EditorTabs(
    ids: List<Any> = emptyList(),
    active: Any? = null,
    carets: Map<Any, TextRange> = emptyMap(),
    history: List<Any> = emptyList()
) {
    var ids by mutableStateOf(ids)
        private set
    private var recent by mutableStateOf(ids - listOfNotNull(active) + listOfNotNull(active))
    val last get() = recent.lastOrNull()
    var history by mutableStateOf((recent.filterNot { it in history } + history).takeLast(RECENT_TABS))
        private set
    val carets = mutableStateMapOf<Any, TextRange>().apply { putAll(carets) }
    var activations by mutableIntStateOf(0)
        private set
    var focusRequests by mutableIntStateOf(0)
        private set
    var jump by mutableStateOf<Pair<Any, TextRange>?>(null)
    private val undo = mutableMapOf<Any, UndoHistory>()

    fun undoHistory(id: Any) =
        undo.getOrPut(id) { UndoHistory() }

    fun active(cached: Set<Any>) =
        recent.lastOrNull { it in cached }

    fun open(opened: List<Any>) {
        ids = ids + opened.filterNot { it in ids }
        opened.forEach(::activate)
    }

    fun activate(id: Any) {
        recent = recent - id + id
        history = (history - id + id).takeLast(RECENT_TABS)
        activations++
        focusRequests++
    }

    fun goTo(id: Any, range: TextRange) {
        jump = id to range
        open(listOf(id))
    }

    fun replace(old: Any, new: Any) {
        fun replaced(tabs: List<Any>) =
            tabs.map { if (it == old) new else it }
                .distinct()
        ids = replaced(ids)
        recent = replaced(recent)
        history = replaced(history)
        carets.remove(old)
            ?.let { carets[new] = it }
        undo.remove(old)
    }

    fun close(id: Any) {
        ids = ids - id
        recent = recent - id
        carets -= id
        undo -= id
    }

    companion object {
        val WHEEL_STEP = 39.dp
        val TAB_TITLE_WIDTH = 120.dp
        val TAB_ICON = 16.dp
        val HIDDEN_TAB_DEADZONE = 10.dp
        val HIDDEN_TABS_BUTTON = 28.dp
        const val RECENT_TABS = 50
    }
}
