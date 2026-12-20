package baron.statistics

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class StatisticsTabs {
    var opened by mutableStateOf(emptyList<List<Any>>())
        private set
    var active by mutableStateOf<List<Any>?>(null)

    fun show(targets: List<Any>) {
        if (targets !in opened) opened = opened + listOf(targets)
        active = targets
    }

    fun closeAll() {
        opened = emptyList()
        active = null
    }

    fun closeOthers() {
        opened = listOfNotNull(active)
    }

    fun close(targets: List<Any>) {
        val at = opened.indexOf(targets)
        opened = opened - listOf(targets).toSet()
        if (active == targets) active = opened.getOrNull(at) ?: opened.lastOrNull()
    }
}
