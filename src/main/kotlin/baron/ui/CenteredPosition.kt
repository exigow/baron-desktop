package baron.ui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider

object CenteredPosition : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ) =
        IntOffset(
            anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2,
            anchorBounds.top + (anchorBounds.height - popupContentSize.height) / 2
        )
}
