package baron.actions.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import baron.language.Strings.Companion.LocalStrings
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.MenuScope
import org.jetbrains.jewel.ui.component.PopupMenu
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.theme.iconButtonStyle

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MenuBarItem(
    entry: MenuEntry,
    menu: MainMenu,
    modifier: Modifier = Modifier,
    items: MenuScope.(close: () -> Unit) -> Unit
) {
    val strings = LocalStrings.current
    val open = menu.open == entry
    val close = { if (menu.open == entry) menu.open = null }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val colors = JewelTheme.iconButtonStyle.colors
    LaunchedEffect(hovered) {
        if (hovered && menu.open != null) menu.open = entry
    }
    Box(modifier) {
        Text(
            entry.title(strings)
                .underlined(),
            Modifier.testTag("menu.${entry.name}")
                .clip(RoundedCornerShape(JewelTheme.iconButtonStyle.metrics.cornerSize))
                .background(
                    if (open) colors.backgroundPressed
                    else if (hovered) colors.backgroundHovered
                    else Color.Transparent
                )
                .hoverable(interaction)
                .clickable(interaction, indication = null) { menu.open = if (open) null else entry }
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
        if (open) {
            PopupMenu(
                onDismissRequest = {
                    if (!hovered) close()
                    true
                },
                horizontalAlignment = Alignment.Start,
                popupProperties = PopupProperties(focusable = true, consumePointerInputOutside = false)
            ) {
                items(close)
            }
        }
    }
}
