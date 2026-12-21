package baron.statistics

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import baron.ui.BaronIcons
import org.jetbrains.jewel.ui.component.FixedCursorPoint
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.Tooltip

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChartHelp(text: String, modifier: Modifier = Modifier) {
    Tooltip(
        { Text(text, Modifier.widthIn(max = 360.dp)) },
        tooltipPlacement = FixedCursorPoint(offset = DpOffset(0.dp, 16.dp))
    ) {
        Icon(BaronIcons.Help, text, modifier)
    }
}
