package baron.completion.lookup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import baron.completion.Completion.Companion.LOOKUP_ROWS
import baron.completion.CompletionFilter.matchedChars
import baron.completion.lookup.CompletionLookup.COUNT_GAP
import baron.completion.lookup.CompletionLookup.LOOKUP_PADDING
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.VerticallyScrollableContainer
import org.jetbrains.jewel.ui.theme.linkStyle
import org.jetbrains.jewel.ui.theme.popupContainerStyle
import org.jetbrains.jewel.ui.theme.scrollbarStyle
import org.jetbrains.jewel.ui.theme.treeStyle

object CompletionLookup {
    val LOOKUP_PADDING = 6.dp
    const val COUNT_GAP = 2
}

@Composable
fun CompletionLookup(
    offered: List<LookupElement>,
    typed: String,
    selected: Int,
    list: LazyListState,
    at: LookupPosition,
    style: TextStyle,
    charWidth: Float,
    onPick: (LookupElement) -> Unit,
    onDismiss: () -> Unit
) {
    val density = LocalDensity.current
    fun info(element: LookupElement) =
        element.infoText ?: AnnotatedString("")

    fun tail(element: LookupElement) =
        element.tailText.orEmpty()

    fun type(element: LookupElement) =
        element.typeText.orEmpty()

    fun width(chars: Int) =
        with(density) { (chars * charWidth).toDp() }

    val typeChars = offered.maxOf { type(it).length }
        .let { if (it > 0) it + COUNT_GAP else 0 }
    val infoChars = offered.maxOf { info(it).length }
    val chars = offered.maxOf { it.lookupString.length + tail(it).length } + COUNT_GAP + typeChars + infoChars
    val rowWidth = width(chars) + LOOKUP_PADDING * 2
    val rowHeight = with(density) { style.lineHeight.toDp() }
    Popup(popupPositionProvider = at, onDismissRequest = onDismiss, properties = PopupProperties(focusable = false)) {
        Box(
            Modifier.background(JewelTheme.popupContainerStyle.colors.background)
                .border(1.dp, JewelTheme.popupContainerStyle.colors.border)
                .padding(1.dp)
        ) {
            VerticallyScrollableContainer(list, Modifier.heightIn(max = rowHeight * LOOKUP_ROWS)) {
                val scrollbar =
                    if (offered.size > LOOKUP_ROWS) JewelTheme.scrollbarStyle.scrollbarVisibility.trackThicknessExpanded
                    else 0.dp
                LazyColumn(Modifier.padding(end = scrollbar), state = list) {
                    itemsIndexed(offered) { i, element ->
                        val active = i == selected
                        val text = buildAnnotatedString {
                            append(element.lookupString)
                            matchedChars(element.lookupString, typed, typos = true).orEmpty()
                                .forEach {
                                    addStyle(
                                        SpanStyle(
                                            color = JewelTheme.linkStyle.colors.content,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        it, it + 1
                                    )
                                }
                            withStyle(SpanStyle(color = JewelTheme.globalColors.text.info)) {
                                append(tail(element))
                            }
                        }
                        val selection = JewelTheme.treeStyle.colors.backgroundSelectedActive
                        Row(
                            Modifier.width(rowWidth)
                                .height(rowHeight)
                                .background(if (active) selection else Color.Transparent)
                                .clickable { onPick(element) }
                                .padding(horizontal = LOOKUP_PADDING)
                                .testTag("completion.item"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text,
                                Modifier.weight(1f),
                                style = style,
                                maxLines = 1,
                                softWrap = false
                            )
                            val info = style.copy(
                                color = JewelTheme.globalColors.text.info,
                                textAlign = TextAlign.End
                            )
                            Text(
                                info(element),
                                Modifier.widthIn(min = width(infoChars)),
                                style = info,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (typeChars > 0) {
                                Text(
                                    type(element),
                                    Modifier.padding(start = width(COUNT_GAP))
                                        .width(width(typeChars - COUNT_GAP)),
                                    style = info,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
