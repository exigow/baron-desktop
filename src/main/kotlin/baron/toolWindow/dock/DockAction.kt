package baron.toolWindow.dock

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import baron.ui.DisabledFilter
import org.jetbrains.jewel.foundation.ExperimentalJewelApi
import org.jetbrains.jewel.foundation.LocalDisabledAppearanceValues
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.FixedCursorPoint
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.IconActionButton
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.Tooltip
import org.jetbrains.jewel.ui.icon.IconKey
import org.jetbrains.jewel.ui.theme.iconButtonStyle

@OptIn(ExperimentalFoundationApi::class, ExperimentalJewelApi::class)
@Composable
fun DockAction(
    icon: IconKey,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interaction: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    if (enabled) {
        IconActionButton(
            icon,
            label,
            onClick,
            modifier = modifier,
            focusable = false,
            interactionSource = interaction
        ) { Text(label) }
        return
    }
    // important detail: a disabled Jewel button costs 10 ms a frame without a GPU, as in the headless UI tests
    val metrics = JewelTheme.iconButtonStyle.metrics
    val values = LocalDisabledAppearanceValues.current
    val grayedOut = remember(values) { ColorFilter.colorMatrix(DisabledFilter.matrix(values)) }
    Tooltip({ Text(label) }, tooltipPlacement = FixedCursorPoint(offset = DpOffset(0.dp, 16.dp))) {
        Box(
            modifier.semantics {
                role = Role.Button
                disabled()
            }
                .defaultMinSize(metrics.minSize.width, metrics.minSize.height)
                .padding(metrics.padding),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, Modifier.graphicsLayer { colorFilter = grayedOut })
        }
    }
}
