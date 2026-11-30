package baron.actions.menu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.theme.menuStyle

@Composable
fun SubmenuTitle(text: String, modifier: Modifier = Modifier) {
    val metrics = JewelTheme.menuStyle.metrics.itemMetrics
    val padding = metrics.contentPadding
    val top = padding.calculateTopPadding()
    val bottom = padding.calculateBottomPadding()
    val stickyClick = Modifier
        .layout { measurable, constraints ->
            val start = (padding.calculateStartPadding(layoutDirection) + metrics.iconSize + 4.dp).roundToPx()
            val end = (padding.calculateEndPadding(layoutDirection) + metrics.iconSize + 4.dp).roundToPx()
            val placeable = measurable.measure(
                Constraints.fixed(
                    constraints.minWidth + start + end,
                    constraints.minHeight + top.roundToPx() + bottom.roundToPx()
                )
            )
            layout(constraints.minWidth, constraints.minHeight) { placeable.placeRelative(-start, -top.roundToPx()) }
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent().changes.filter { it.changedToDown() || it.changedToUp() }
                        .forEach { it.consume() }
                }
            }
        }
    Box(
        modifier.fillMaxWidth()
            .heightIn(min = metrics.minHeight - top - bottom),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text)
        Box(
            Modifier.matchParentSize()
                .then(stickyClick)
        )
    }
}
