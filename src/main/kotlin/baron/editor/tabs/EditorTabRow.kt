package baron.editor.tabs

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import baron.editor.tabs.EditorTabs.Companion.HIDDEN_TABS_BUTTON
import baron.editor.tabs.EditorTabs.Companion.HIDDEN_TAB_DEADZONE
import baron.editor.tabs.EditorTabs.Companion.TAB_ICON
import baron.editor.tabs.EditorTabs.Companion.TAB_TITLE_WIDTH
import baron.editor.tabs.EditorTabs.Companion.WHEEL_STEP
import kotlinx.coroutines.launch
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.intui.standalone.styling.Editor
import org.jetbrains.jewel.intui.standalone.styling.dark
import org.jetbrains.jewel.intui.standalone.styling.light
import org.jetbrains.jewel.ui.component.SimpleTabContent
import org.jetbrains.jewel.ui.component.TabData
import org.jetbrains.jewel.ui.component.TabStrip
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.styling.ScrollbarStyle
import org.jetbrains.jewel.ui.component.styling.ScrollbarVisibility
import org.jetbrains.jewel.ui.component.styling.TabColors
import org.jetbrains.jewel.ui.component.styling.TabStyle
import org.jetbrains.jewel.ui.theme.editorTabStyle
import org.jetbrains.jewel.ui.theme.linkStyle
import kotlin.time.Duration

@Composable
fun EditorTabRow(
    opened: List<Any>,
    active: Any?,
    activations: Int,
    isEdited: (Any) -> Boolean,
    title: (Any) -> String,
    icon: @Composable (Any) -> Unit,
    focused: Boolean,
    onActivate: (Any) -> Unit,
    onClose: (Any) -> Unit,
    modifier: Modifier = Modifier
) {
    val base = JewelTheme.editorTabStyle
    val scrollbar = base.scrollbarStyle.let {
        ScrollbarStyle(
            it.colors,
            it.metrics,
            it.trackClickBehavior,
            ScrollbarVisibility.WhenScrolling(
                trackThickness = 0.dp,
                trackThicknessExpanded = 0.dp,
                trackPadding = PaddingValues(0.dp),
                trackPaddingWithBorder = PaddingValues(0.dp),
                trackColorAnimationDuration = Duration.ZERO,
                expandAnimationDuration = Duration.ZERO,
                thumbColorAnimationDuration = Duration.ZERO,
                lingerDuration = Duration.ZERO
            )
        )
    }
    val style = TabStyle(
        when {
            focused -> base.colors
            JewelTheme.isDark -> TabColors.Editor.dark(underlineSelected = JewelTheme.globalColors.text.disabled)
            else -> TabColors.Editor.light(underlineSelected = JewelTheme.globalColors.text.disabled)
        },
        base.metrics,
        base.icons,
        base.contentAlpha,
        scrollbar
    )
    val scroll = remember { TabRowScroll() }
    val scope = rememberCoroutineScope()
    val tabs = opened.map { tab ->
        TabData.Editor(
            selected = tab == active,
            content = { state ->
                SimpleTabContent(state, icon = { Box(Modifier.size(TAB_ICON)) { icon(tab) } }) {
                    Text(
                        title(tab),
                        Modifier.widthIn(max = TAB_TITLE_WIDTH)
                            .testTag("editor.tab"),
                        color = if (isEdited(tab)) JewelTheme.linkStyle.colors.content else Color.Unspecified,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1
                    )
                }
            },
            onClose = { onClose(tab) },
            onClick = { onActivate(tab) }
        )
    }
    val wheel = Modifier.pointerInput(scroll) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type != PointerEventType.Scroll) continue
                val delta = event.changes.sumOf { (it.scrollDelta.x + it.scrollDelta.y).toDouble() }
                    .toFloat()
                event.changes.forEach { it.consume() }
                scroll.target =
                    (scroll.target.coerceIn(0f, scroll.max) + delta * WHEEL_STEP.toPx()).coerceIn(0f, scroll.max)
                scroll.animation?.cancel()
                scroll.animation = scope.launch {
                    animate(scroll.offset, scroll.target, animationSpec = tween(150)) { value, _ ->
                        scroll.offset = value
                    }
                }
            }
        }
    }
    SubcomposeLayout(
        modifier.fillMaxWidth()
            .background(JewelTheme.globalColors.panelBackground)
            .clipToBounds()
            .then(wheel)
    ) { constraints ->
        val widths = tabs.mapIndexed { i, tab ->
            subcompose(opened[i]) { TabStrip(listOf(tab), style) }.single()
                .maxIntrinsicWidth(constraints.maxHeight)
        }
        val starts = widths.runningFold(0) { x, w -> x + w }
        val total = starts.last()
        val buttonWidth = HIDDEN_TABS_BUTTON.roundToPx()
        val width = constraints.maxWidth - buttonWidth
        val room = width - if (total > width) buttonWidth else 0
        scroll.max = (total - room).coerceAtLeast(0)
            .toFloat()
        var offset = scroll.offset.coerceIn(0f, scroll.max)
            .toInt()
        val activeIndex = opened.indexOf(active)
        if (activeIndex >= 0 && scroll.revealed != activations to room) {
            scroll.revealed = activations to room
            val start = starts[activeIndex] - offset
            val end = starts[activeIndex + 1] - offset
            if (start < 0 || end - start > room) offset += start
            else if (end > room) offset += end - room
            scroll.animation?.cancel()
            scroll.offset = offset.toFloat()
            scroll.target = scroll.offset
        }

        val row = subcompose("row") { TabStrip(tabs, style, Modifier.focusProperties { canFocus = false }) }.single()
            .measure(Constraints.fixedWidth(total))
        val deadzone = HIDDEN_TAB_DEADZONE.roundToPx()
        val hidden =
            opened.indices.filter { starts[it] - offset < -deadzone || starts[it + 1] - offset > room + deadzone }
        val (left, right) = hidden.partition { starts[it] < offset }
        val button = if (total <= width) null else subcompose("hidden") {
            HiddenTabsButton(left.map(opened::get), right.map(opened::get), title, onActivate)
        }.single()
            .measure(Constraints.fixed(buttonWidth, row.height))
        val actions = subcompose("actions") {
            TabActionsButton(
                onCloseAll = { opened.forEach(onClose) },
                onCloseOthers = {
                    opened.filter { it != active }
                        .forEach(onClose)
                }
            )
        }.single()
            .measure(Constraints.fixed(buttonWidth, row.height))
        layout(constraints.maxWidth, row.height) {
            row.place(-offset, 0)
            button?.place(room, 0)
            actions.place(width, 0)
        }
    }
}
