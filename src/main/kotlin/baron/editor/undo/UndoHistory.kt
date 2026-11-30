package baron.editor.undo

import androidx.compose.ui.text.input.TextFieldValue
import baron.editor.EditorText.typedChar

class UndoHistory {
    private val done = mutableListOf<UndoStep>()
    private val undone = mutableListOf<UndoStep>()

    fun record(before: TextFieldValue, after: TextFieldValue) {
        track(before)
        if (before.text == after.text) return
        val kind = kindOf(before, after)
        val last = done.lastOrNull()
        val continued = last != null && undone.isEmpty() && kind != UndoKind.Other && last.kind == kind &&
            last.after.selection == before.selection && !startsWord(kind, after)
        undone.clear()
        if (last != null && continued) done[done.lastIndex] = UndoStep(last.before, after, kind)
        else add(UndoStep(before, after, kind))
    }

    fun track(current: TextFieldValue) {
        val known = done.lastOrNull()?.after ?: undone.lastOrNull()?.before ?: return
        if (known.text == current.text) return
        undone.clear()
        add(UndoStep(known, current, UndoKind.Other))
    }

    fun undo(current: TextFieldValue): TextFieldValue? {
        track(current)
        val step = done.removeLastOrNull() ?: return null
        undone += step
        return step.before
    }

    fun redo(current: TextFieldValue): TextFieldValue? {
        track(current)
        val step = undone.removeLastOrNull() ?: return null
        done += step
        return step.after
    }

    private fun add(step: UndoStep) {
        done += step
        if (done.size > MAX_STEPS) done.removeFirst()
    }

    private fun kindOf(before: TextFieldValue, after: TextFieldValue): UndoKind {
        val at = after.selection.end
        val erased =
            before.selection.collapsed && after.selection.collapsed &&
                at in before.selection.end - 1..before.selection.end &&
                at < before.text.length && before.text.removeRange(at, at + 1) == after.text
        return when {
            before.selection.collapsed && typedChar(before, after) -> UndoKind.Typing
            erased -> UndoKind.Erasing
            else -> UndoKind.Other
        }
    }

    private fun startsWord(kind: UndoKind, after: TextFieldValue): Boolean {
        val at = after.selection.end
        return kind == UndoKind.Typing && at >= 2 &&
            !after.text[at - 1].isWhitespace() && after.text[at - 2].isWhitespace()
    }

    companion object {
        const val MAX_STEPS = 1000
    }
}
