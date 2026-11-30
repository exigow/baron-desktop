package baron.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.relocation.BringIntoViewModifierNode

object IgnoreBringIntoView : ModifierNodeElement<IgnoreBringIntoView.Node>() {
    override fun create() =
        Node()

    override fun update(node: Node) =
        Unit

    override fun hashCode() =
        System.identityHashCode(this)

    override fun equals(other: Any?) =
        other === this

    class Node : Modifier.Node(), BringIntoViewModifierNode {
        override suspend fun bringIntoView(childCoordinates: LayoutCoordinates, boundsProvider: () -> Rect?) =
            Unit
    }
}
