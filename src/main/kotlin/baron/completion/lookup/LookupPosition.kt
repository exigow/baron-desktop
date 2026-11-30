package baron.completion.lookup

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider

data class LookupPosition(
    val x: Int,
    val top: Int,
    val bottom: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val below = anchorBounds.top + bottom
        val y =
            if (below + popupContentSize.height <= windowSize.height) below
            else anchorBounds.top + top - popupContentSize.height
        return IntOffset(anchorBounds.left + x, y)
    }
}
