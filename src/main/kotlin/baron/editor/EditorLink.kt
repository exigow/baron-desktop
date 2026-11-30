package baron.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp

class EditorLink(
    val range: TextRange,
    val reference: EditorReference,
    val inlay: Boolean = false
) {
    companion object {
        val ICON_SIZE = 20.dp
        val BULB_SIZE = 16.dp
        const val ICON_CHARS = 3
        const val INLAY_CHARS = 2
    }
}
