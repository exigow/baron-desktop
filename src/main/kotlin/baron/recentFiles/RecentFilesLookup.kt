package baron.recentFiles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import baron.completion.CompletionFilter.matchedChars
import baron.recentFiles.RecentFiles.Companion.RECENT_ROWS
import baron.recentFiles.RecentFilesLookup.RECENT_ROW_HEIGHT
import baron.recentFiles.RecentFilesLookup.RECENT_WIDTH
import baron.ui.BaronIcons
import baron.ui.CenteredPosition
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.VerticallyScrollableContainer
import org.jetbrains.jewel.ui.theme.linkStyle
import org.jetbrains.jewel.ui.theme.popupContainerStyle
import org.jetbrains.jewel.ui.theme.scrollbarStyle
import org.jetbrains.jewel.ui.theme.treeStyle

object RecentFilesLookup {
    val RECENT_WIDTH = 400.dp
    val RECENT_ROW_HEIGHT = 24.dp
}

@Composable
fun RecentFilesLookup(
    recent: RecentFiles,
    offered: List<Any>,
    title: (Any) -> String,
    isEdited: (Any) -> Boolean,
    icon: @Composable (Any) -> Unit,
    onPick: (Any) -> Unit
) {
    if (!recent.shown) return
    val selected = recent.selected.coerceIn(0, (offered.size - 1).coerceAtLeast(0))
    Popup(
        popupPositionProvider = CenteredPosition,
        onDismissRequest = recent::close,
        properties = PopupProperties(focusable = false)
    ) {
        Column(
            Modifier.width(RECENT_WIDTH)
                .background(JewelTheme.popupContainerStyle.colors.background)
                .border(1.dp, JewelTheme.popupContainerStyle.colors.border)
                .padding(vertical = 4.dp)
        ) {
            if (recent.typed.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth()
                        .height(RECENT_ROW_HEIGHT)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(BaronIcons.Search, null)
                    Text(
                        recent.typed,
                        color = if (offered.isEmpty()) JewelTheme.globalColors.text.error else Color.Unspecified,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            VerticallyScrollableContainer(recent.list, Modifier.heightIn(max = RECENT_ROW_HEIGHT * RECENT_ROWS)) {
                val scrollbar =
                    if (offered.size > RECENT_ROWS) JewelTheme.scrollbarStyle.scrollbarVisibility.trackThicknessExpanded
                    else 0.dp
                LazyColumn(Modifier.padding(end = scrollbar), state = recent.list) {
                    itemsIndexed(offered) { i, tab ->
                        val active = i == selected
                        val name = title(tab)
                        val text = buildAnnotatedString {
                            append(name)
                            matchedChars(name, recent.typed).orEmpty()
                                .forEach {
                                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), it, it + 1)
                                }
                        }
                        val selection = JewelTheme.treeStyle.colors.backgroundSelectedActive
                        Row(
                            Modifier.fillMaxWidth()
                                .height(RECENT_ROW_HEIGHT)
                                .background(if (active) selection else Color.Transparent)
                                .clickable { onPick(tab) }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            icon(tab)
                            Text(
                                text,
                                color = when {
                                    active -> JewelTheme.globalColors.text.selected
                                    isEdited(tab) -> JewelTheme.linkStyle.colors.content
                                    else -> Color.Unspecified
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
