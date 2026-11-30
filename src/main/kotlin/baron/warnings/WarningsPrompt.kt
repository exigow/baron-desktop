package baron.warnings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.language.Strings.Companion.LocalStrings
import baron.ui.BaronIcons
import baron.ui.Prompt
import baron.warnings.WarningsPrompt.HEIGHT
import baron.warnings.WarningsPrompt.LIST_WEIGHT
import baron.warnings.WarningsPrompt.ROW_HEIGHT
import baron.warnings.WarningsPrompt.WIDTH
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.PopupMenu
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.VerticallyScrollableContainer
import org.jetbrains.jewel.ui.theme.scrollbarStyle
import org.jetbrains.jewel.ui.theme.textFieldStyle
import org.jetbrains.jewel.ui.theme.treeStyle

object WarningsPrompt {
    val WIDTH = 640.dp
    val HEIGHT = 280.dp
    val ROW_HEIGHT = 24.dp
    const val LIST_WEIGHT = 0.6f
}

@Composable
fun WarningsPrompt(
    disabledWarnings: Set<String>,
    warningSeverities: Map<String, Severity>,
    onSave: (Set<String>, Map<String, Severity>) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val rows = WarningContributor.ALL
    var disabled by remember { mutableStateOf(disabledWarnings) }
    var severities by remember { mutableStateOf(warningSeverities) }
    var opened by remember { mutableStateOf<Int?>(null) }
    var selected by remember { mutableIntStateOf(0) }
    var focused by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val listFocus = remember { FocusRequester() }
    val rowHeight = with(LocalDensity.current) { ROW_HEIGHT.roundToPx() }
    fun severityOf(row: Int): Severity? =
        rows[row].let { warning -> (severities[warning.name] ?: warning.severity).takeIf { warning.name !in disabled } }

    fun setSeverity(row: Int, severity: Severity?) {
        val warning = rows[row]
        disabled = if (severity == null) disabled + warning.name else disabled - warning.name
        if (severity != null) {
            severities =
                if (severity == warning.severity) severities - warning.name else severities + (warning.name to severity)
        }
    }

    fun severityLabel(severity: Severity?): String =
        strings.message(
            when (severity) {
                null -> "warnings.severity.disabled"
                Severity.Warning -> "warnings.severity.warning"
                Severity.Error -> "warnings.severity.error"
            }
        )

    val colors = JewelTheme.globalColors

    fun severityColor(severity: Severity?): Color =
        when (severity) {
            null -> colors.text.info
            Severity.Warning -> colors.outlines.focusedWarning
            Severity.Error -> colors.text.error
        }

    fun select(row: Int) {
        selected = row.coerceIn(0, rows.lastIndex)
    }
    LaunchedEffect(selected) {
        val info = list.layoutInfo
        val viewport = info.viewportEndOffset - info.viewportStartOffset
        val item = info.visibleItemsInfo.find { it.index == selected }
        when {
            item == null && selected > list.firstVisibleItemIndex ||
                item != null && item.offset + item.size > viewport ->
                list.scrollToItem(selected, rowHeight - viewport)

            item == null || item.offset < 0 -> list.scrollToItem(selected)
        }
    }
    Prompt(
        strings.message("settings.warnings"),
        null,
        strings.message("button.save"),
        true,
        { onSave(disabled, severities) },
        onCancel,
        modifier,
        initialFocus = listFocus,
        width = WIDTH
    ) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.height(HEIGHT)) {
            VerticallyScrollableContainer(
                list,
                Modifier.weight(LIST_WEIGHT)
                    .fillMaxHeight()
                    .border(1.dp, if (focused) colors.outlines.focused else JewelTheme.textFieldStyle.colors.border)
                    .padding(1.dp)
                    .background(Color.Black.copy(alpha = if (JewelTheme.isDark) 0.25f else 0.1f))
                    .focusRequester(listFocus)
                    .onFocusChanged { focused = it.isFocused }
                    .onPreviewKeyEvent {
                        if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (it.key) {
                            Key.DirectionUp -> select(selected - 1)
                            Key.DirectionDown -> select(selected + 1)
                            Key.MoveHome -> select(0)
                            Key.MoveEnd -> select(rows.lastIndex)
                            Key.Spacebar -> opened = selected
                            else -> return@onPreviewKeyEvent false
                        }
                        true
                    }
                    .focusable()
            ) {
                val scrollbar =
                    if (list.canScrollForward || list.canScrollBackward) {
                        JewelTheme.scrollbarStyle.scrollbarVisibility.trackThicknessExpanded
                    } else {
                        0.dp
                    }
                LazyColumn(Modifier.padding(end = scrollbar), state = list) {
                    itemsIndexed(rows) { i, warning ->
                        val active = i == selected
                        fun pick() {
                            selected = i
                            listFocus.requestFocus()
                        }
                        Row(
                            Modifier.fillMaxWidth()
                                .height(ROW_HEIGHT)
                                .background(
                                    when {
                                        !active -> Color.Transparent
                                        focused -> JewelTheme.treeStyle.colors.backgroundSelectedActive
                                        else -> JewelTheme.treeStyle.colors.backgroundSelected
                                    }
                                )
                                .focusProperties { canFocus = false }
                                .clickable { pick() }
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val severity = severityOf(i)
                            Text(
                                warning.label(strings),
                                Modifier.weight(1f),
                                color = if (active && focused) colors.text.selected else Color.Unspecified,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box {
                                Row(
                                    Modifier.fillMaxHeight()
                                        .focusProperties { canFocus = false }
                                        .clickable {
                                            pick()
                                            opened = i
                                        },
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        severityLabel(severity),
                                        color = severityColor(severity),
                                        maxLines = 1
                                    )
                                    Icon(BaronIcons.Dropdown, null)
                                }
                                if (opened == i) {
                                    fun close() {
                                        opened = null
                                        listFocus.requestFocus()
                                    }
                                    PopupMenu(
                                        onDismissRequest = {
                                            close()
                                            true
                                        },
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        (listOf(null) + Severity.entries.reversed()).forEach { choice ->
                                            selectableItem(
                                                selected = false,
                                                iconKey = BaronIcons.Checked.takeIf { choice == severity },
                                                onClick = {
                                                    setSeverity(i, choice)
                                                    close()
                                                }
                                            ) { Text(severityLabel(choice), color = severityColor(choice)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            VerticallyScrollableContainer(
                Modifier.weight(1f - LIST_WEIGHT)
                    .fillMaxHeight()
            ) {
                SelectionContainer {
                    Text(rows[selected].description(strings), Modifier.fillMaxWidth())
                }
            }
        }
    }
}
