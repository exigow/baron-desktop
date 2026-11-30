package baron.util

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

object SystemClipboard {
    fun copyToClipboard(text: String) =
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
}
