package baron.edits

import androidx.compose.runtime.mutableStateMapOf

open class RowEdits<T>(
    restored: Map<Long, Edit>,
    private val idOf: (T) -> Long,
    val savedText: (T) -> String
) {
    protected val edits = mutableStateMapOf<Long, Edit>().apply { putAll(restored) }

    open fun isEdited(id: Long) =
        id in edits

    fun all() =
        edits.toMap()

    fun editedIds() =
        edits.keys.toSet()

    fun text(row: T) =
        edits[idOf(row)]?.text ?: savedText(row)

    fun change(row: T, text: String) =
        store(row, text, edits[idOf(row)]?.client)

    fun rollback(ids: Collection<Long>) {
        ids.forEach { edits.remove(it) }
    }

    fun of(rows: List<T>) =
        rows.filter { isEdited(idOf(it)) }
            .associateWith { edits[idOf(it)] ?: Edit(text(it), savedText(it)) }

    fun settle(rows: Collection<T>) {
        rows.forEach { row ->
            if (edits[idOf(row)]?.let { isSaved(row, it.text, it.client) } == true) edits.remove(
                idOf(
                    row
                )
            )
        }
    }

    protected fun store(row: T, text: String, client: ClientBinding?) {
        val id = idOf(row)
        if (isSaved(row, text, client)) edits.remove(id)
        else edits[id] = Edit(text, edits[id]?.base ?: savedText(row), client)
    }

    protected fun editedName(row: T) =
        edits[idOf(row)]?.text?.substringBefore('\n')

    protected open fun isSaved(row: T, text: String, client: ClientBinding?) =
        text == savedText(row)
}
