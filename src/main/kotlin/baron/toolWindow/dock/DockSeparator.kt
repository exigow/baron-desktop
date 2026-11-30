package baron.toolWindow.dock

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.Orientation
import org.jetbrains.jewel.ui.component.Divider
import org.jetbrains.jewel.ui.theme.menuStyle

@Composable
fun DockSeparator(modifier: Modifier = Modifier) {
    Divider(
        Orientation.Vertical,
        modifier.padding(horizontal = 3.dp)
            .height(16.dp),
        color = JewelTheme.menuStyle.colors.itemColors.separator
    )
}
