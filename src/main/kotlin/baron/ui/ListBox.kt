package baron.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.InputFieldState
import org.jetbrains.jewel.ui.component.VerticallyScrollableContainer
import org.jetbrains.jewel.ui.theme.scrollbarStyle
import org.jetbrains.jewel.ui.theme.textFieldStyle

@Composable
fun ListBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val style = JewelTheme.textFieldStyle
    val state = InputFieldState.of(enabled = true)
    val background by style.colors.backgroundFor(state)
    val border by style.colors.borderFor(state)
    val shape = RoundedCornerShape(style.metrics.cornerSize)
    val scroll = rememberScrollState()
    VerticallyScrollableContainer(
        modifier.fillMaxWidth()
            .background(background, shape)
            .border(style.metrics.borderWidth, border, shape)
            .padding(style.metrics.borderWidth),
        scrollState = scroll
    ) {
        val scrollbar =
            if (scroll.canScrollForward || scroll.canScrollBackward) {
                JewelTheme.scrollbarStyle.scrollbarVisibility.trackThicknessExpanded
            } else {
                0.dp
            }
        Column(
            Modifier.padding(end = scrollbar)
                .padding(vertical = 4.dp),
            content = content
        )
    }
}
