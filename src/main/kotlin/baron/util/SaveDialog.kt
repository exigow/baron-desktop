package baron.util

import java.awt.FileDialog
import java.awt.Frame
import java.awt.KeyboardFocusManager
import java.nio.file.Path
import kotlin.io.path.Path

object SaveDialog {
    fun ask(title: String, fileName: String): Path? {
        val owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow as? Frame
        val dialog = FileDialog(owner, title, FileDialog.SAVE)
        val extension = "." + fileName.substringAfterLast('.')
        dialog.file = fileName
        dialog.isVisible = true
        val picked = dialog.file ?: return null
        val named = if (picked.endsWith(extension, ignoreCase = true)) picked else picked + extension
        return Path(dialog.directory.orEmpty(), named)
    }
}
