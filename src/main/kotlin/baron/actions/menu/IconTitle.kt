package baron.actions.menu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.intellij.platform.icons.IconDescriptor
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.theme.menuStyle

@Composable
fun IconTitle(icon: IconDescriptor, modifier: Modifier = Modifier, title: @Composable () -> Unit) {
    val size = JewelTheme.menuStyle.metrics.itemMetrics.iconSize
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        Icon(
            icon,
            null,
            Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(0, placeable.height) { placeable.placeRelative(-(size + 4.dp).roundToPx(), 0) }
            }
                .size(size)
        )
        title()
    }
}
