package baron.editor.undo

import androidx.compose.ui.text.input.TextFieldValue

class UndoStep(
    val before: TextFieldValue,
    val after: TextFieldValue,
    val kind: UndoKind
)
