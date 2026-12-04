package baron

import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard

class MemoryClipboard : Clipboard {
    private var entry: ClipEntry? = null

    override suspend fun getClipEntry(): ClipEntry? =
        entry

    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        entry = clipEntry
    }
}
