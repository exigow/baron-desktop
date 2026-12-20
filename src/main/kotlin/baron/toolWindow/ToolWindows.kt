package baron.toolWindow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isTertiary
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import baron.language.Strings.Companion.LocalStrings
import baron.toolWindow.ToolWindows.DRAGGED_ALPHA
import baron.toolWindow.ToolWindows.DRAG_OVERLAY_ALPHA
import baron.toolWindow.ToolWindows.HorizontalResize
import baron.toolWindow.ToolWindows.MIN_DETAILS
import baron.toolWindow.ToolWindows.MIN_DETAILS_HEIGHT
import baron.toolWindow.ToolWindows.MIN_DOCK
import baron.toolWindow.ToolWindows.QUARTER_TURN
import baron.toolWindow.ToolWindows.STRIPE
import baron.toolWindow.ToolWindows.TAB_UNDERLINE
import baron.toolWindow.ToolWindows.VerticalResize
import baron.toolWindow.ToolWindows.dragsToolWindow
import baron.toolWindow.ToolWindows.quarterTurn
import baron.toolWindow.ToolWindows.resizeTag
import baron.toolWindow.dock.DockAction
import baron.toolWindow.dock.DockDrag
import baron.toolWindow.dock.DockSide
import baron.ui.BaronIcons
import baron.ui.Placed
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.Orientation
import org.jetbrains.jewel.ui.component.Divider
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.theme.iconButtonStyle
import org.jetbrains.jewel.ui.theme.popupContainerStyle
import java.awt.Cursor
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.Orientation as GestureOrientation

object ToolWindows {
    val MIN_DOCK = 60.dp
    val INITIAL_DOCK = 280.dp
    val MIN_DETAILS = 200.dp
    val HorizontalResize = PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR))
    val STRIPE = 22.dp
    val INITIAL_BOTTOM_DOCK = 280.dp
    val MIN_DETAILS_HEIGHT = 120.dp
    val VerticalResize = PointerIcon(Cursor(Cursor.N_RESIZE_CURSOR))
    val TAB_UNDERLINE = 2.dp
    val DRAG_THRESHOLD = 8.dp
    const val INITIAL_SPLIT = 0.5f
    const val QUARTER_TURN = 90f
    const val DRAGGED_ALPHA = 0.4f
    const val DRAG_OVERLAY_ALPHA = 0.85f

    fun Modifier.dragsToolWindow(
        window: ToolWindow,
        layout: ToolWindowLayout,
        drag: DockDrag,
        coordinates: () -> LayoutCoordinates?
    ) =
        pointerInput(window, layout, drag) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val threshold = DRAG_THRESHOLD.toPx()
                var dragging = false
                var released = false
                try {
                    var change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                    while (change != null && change.pressed) {
                        if (!dragging && (change.position - down.position).getDistance() >= threshold) {
                            dragging = true
                            coordinates()?.let { drag.start(window, it, down.position) }
                        }
                        if (dragging) {
                            change.consume()
                            coordinates()?.let { drag.move(it, change.position, layout) }
                        }
                        change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                    }
                    released = change != null
                } finally {
                    if (dragging) if (released) drag.drop(layout) else drag.cancel()
                }
            }
        }

    fun resizeTag(side: DockSide) =
        Modifier.testTag("toolWindow.resize.${side.name}")

    fun Modifier.quarterTurn(clockwise: Boolean) =
        layout { measurable, constraints ->
            val placeable = measurable.measure(
                Constraints(
                    minWidth = constraints.minHeight,
                    maxWidth = constraints.maxHeight,
                    minHeight = constraints.minWidth,
                    maxHeight = constraints.maxWidth
                )
            )
            layout(placeable.height, placeable.width) {
                placeable.placeWithLayer(
                    (placeable.height - placeable.width) / 2,
                    (placeable.width - placeable.height) / 2
                ) {
                    rotationZ = if (clockwise) QUARTER_TURN else -QUARTER_TURN
                }
            }
        }
}

@Composable
fun ToolWindowArea(
    layout: ToolWindowLayout,
    focusOf: (ToolWindow) -> FocusRequester,
    editorFocus: FocusRequester,
    tabs: (ToolWindow) -> (@Composable RowScope.(active: Boolean) -> Unit)?,
    actions: @Composable RowScope.(ToolWindow) -> Unit,
    center: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (ToolWindow) -> Unit
) {
    val drag = remember { DockDrag() }
    fun hide(window: ToolWindow) {
        if (layout.focused == window) editorFocus.requestFocus()
        layout.hide(window)
    }

    fun click(window: ToolWindow) =
        if (window in layout.visible) hide(window) else layout.activate(window)

    val frame: @Composable (ToolWindow) -> Unit = { window ->
        ToolWindowFrame(
            window,
            layout,
            drag,
            focusOf(window),
            onHide = { hide(window) },
            tabs = tabs(window),
            actions = { actions(window) }) {
            content(window)
        }
    }

    fun shown(side: DockSide) =
        layout.shown(side, false) != null || layout.shown(side, true) != null
    Box(modifier.onPlaced { drag.area = it }) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.weight(1f)
                    .fillMaxWidth()
            ) {
                Stripe(DockSide.Left, layout, drag, ::click)
                BoxWithConstraints(
                    Modifier.weight(1f)
                        .fillMaxHeight()
                ) {
                    val maxBottom = (maxHeight - MIN_DETAILS_HEIGHT).coerceAtLeast(MIN_DOCK)
                    val bottom = layout.size(DockSide.Bottom)
                        .coerceIn(MIN_DOCK, maxBottom)
                    Column(Modifier.fillMaxSize()) {
                        BoxWithConstraints(
                            Modifier.weight(1f)
                                .fillMaxWidth()
                        ) {
                            val leftShown = shown(DockSide.Left)
                            val rightShown = shown(DockSide.Right)
                            val maxLeft =
                                (maxWidth - MIN_DETAILS - if (rightShown) MIN_DOCK else 0.dp).coerceAtLeast(MIN_DOCK)
                            val left = if (leftShown) layout.size(DockSide.Left)
                                .coerceIn(MIN_DOCK, maxLeft) else 0.dp
                            val maxRight = (maxWidth - MIN_DETAILS - left).coerceAtLeast(MIN_DOCK)
                            val right = layout.size(DockSide.Right)
                                .coerceIn(MIN_DOCK, maxRight)

                            fun resize(side: DockSide, max: Dp, by: Dp) {
                                layout.sizes[side] =
                                    (layout.size(side)
                                        .coerceIn(MIN_DOCK, max) + by).coerceIn(MIN_DOCK, max)
                            }
                            Row(Modifier.fillMaxSize()) {
                                if (leftShown) {
                                    Box(
                                        Modifier.width(left)
                                            .fillMaxHeight()
                                    ) {
                                        DockedGroups(
                                            DockSide.Left,
                                            layout,
                                            frame = frame
                                        )
                                    }
                                    ResizeDivider(
                                        Orientation.Vertical,
                                        { resize(DockSide.Left, maxLeft, it) },
                                        resizeTag(DockSide.Left)
                                    )
                                }
                                Box(
                                    Modifier.weight(1f)
                                        .fillMaxHeight()
                                        .clipToBounds()
                                ) { center() }
                                if (rightShown) {
                                    ResizeDivider(
                                        Orientation.Vertical,
                                        { resize(DockSide.Right, maxRight, -it) },
                                        resizeTag(DockSide.Right)
                                    )
                                    Box(
                                        Modifier.width(right)
                                            .fillMaxHeight()
                                    ) {
                                        DockedGroups(
                                            DockSide.Right,
                                            layout,
                                            frame = frame
                                        )
                                    }
                                }
                            }
                        }
                        if (shown(DockSide.Bottom)) {
                            ResizeDivider(Orientation.Horizontal, {
                                layout.sizes[DockSide.Bottom] =
                                    (layout.size(DockSide.Bottom)
                                        .coerceIn(MIN_DOCK, maxBottom) - it).coerceIn(
                                        MIN_DOCK,
                                        maxBottom
                                    )
                            }, resizeTag(DockSide.Bottom))
                            Box(
                                Modifier.fillMaxWidth()
                                    .height(bottom)
                            ) { DockedGroups(DockSide.Bottom, layout, frame = frame) }
                        }
                    }
                }
                Stripe(DockSide.Right, layout, drag, ::click)
            }
            Stripe(DockSide.Bottom, layout, drag, ::click)
        }
        DragOverlay(drag, layout)
    }
}

@Composable
fun DockedGroups(
    side: DockSide,
    layout: ToolWindowLayout,
    modifier: Modifier = Modifier,
    frame: @Composable (ToolWindow) -> Unit
) {
    val primary = layout.shown(side, false)
    val secondary = layout.shown(side, true)
    val currentFrame by rememberUpdatedState(frame)
    val frames = remember { ToolWindow.entries.associateWith { window -> movableContentOf { currentFrame(window) } } }
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (primary == null || secondary == null) {
            (primary ?: secondary)?.let { frames.getValue(it)() }
            return@BoxWithConstraints
        }
        val total = if (side.vertical) maxHeight else maxWidth
        val split = layout.split(side)
        val resize = { by: Dp -> layout.splits[side] = (layout.split(side) + by / total).coerceIn(0.1f, 0.9f) }
        if (side.vertical) Column(Modifier.fillMaxSize()) {
            Box(
                Modifier.weight(split)
                    .fillMaxWidth()
            ) { frames.getValue(primary)() }
            ResizeDivider(Orientation.Horizontal, resize)
            Box(
                Modifier.weight(1f - split)
                    .fillMaxWidth()
            ) { frames.getValue(secondary)() }
        } else Row(Modifier.fillMaxSize()) {
            Box(
                Modifier.weight(split)
                    .fillMaxHeight()
            ) { frames.getValue(primary)() }
            ResizeDivider(Orientation.Vertical, resize)
            Box(
                Modifier.weight(1f - split)
                    .fillMaxHeight()
            ) { frames.getValue(secondary)() }
        }
    }
}

@Composable
fun ToolWindowFrame(
    window: ToolWindow,
    layout: ToolWindowLayout,
    drag: DockDrag,
    focusRequester: FocusRequester,
    onHide: () -> Unit,
    tabs: (@Composable RowScope.(active: Boolean) -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val strings = LocalStrings.current
    val active = layout.focused == window && LocalWindowInfo.current.isWindowFocused
    val title = remember { Placed() }
    LaunchedEffect(layout.focusRequest) {
        if (layout.focusRequest != window) return@LaunchedEffect
        layout.focusRequest = null
        focusRequester.requestFocus()
    }
    Column(
        modifier.fillMaxSize()
            .onFocusChanged {
                if (it.hasFocus) layout.focused = window else if (layout.focused == window) layout.focused = null
            }) {
        Row(
            Modifier.fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.weight(1f)
                    .fillMaxHeight()
                    .onPlaced { title.coordinates = it }
                    .dragsToolWindow(window, layout, drag) { title.coordinates },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (tabs == null) window.title(strings) else "${window.title(strings)}:",
                    Modifier.padding(start = 12.dp, end = if (tabs == null) 12.dp else 4.dp, top = 6.dp, bottom = 6.dp),
                    maxLines = 1
                )
                tabs?.invoke(this, active)
            }
            actions()
            DockAction(BaronIcons.Hide, strings.message("toolwindow.hide"), onClick = onHide)
        }
        Divider(Orientation.Horizontal, Modifier.fillMaxWidth())
        content()
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ToolWindowTab(
    selected: Boolean,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val colors = JewelTheme.globalColors
    val underline = if (active) colors.outlines.focused else colors.text.disabled
    val hover = JewelTheme.iconButtonStyle.colors.backgroundHovered
    Row(
        modifier.fillMaxHeight()
            .background(if (hovered && !selected) hover else Color.Transparent)
            .drawBehind {
                if (!selected) return@drawBehind
                val thickness = TAB_UNDERLINE.toPx()
                drawRect(underline, Offset(0f, size.height - thickness), Size(size.width, thickness))
            }
            .hoverable(interaction)
            .clickable(interaction, indication = null, onClick = onClick)
            .onPointerEvent(PointerEventType.Release) { if (it.button.isTertiary) onClose?.invoke() }
            .padding(start = 8.dp, end = if (onClose == null) 8.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
        if (onClose != null) {
            val close = remember { MutableInteractionSource() }
            val closeHovered by close.collectIsHoveredAsState()
            Spacer(Modifier.width(4.dp))
            Icon(
                if (closeHovered) BaronIcons.CloseTabHovered else BaronIcons.CloseTab,
                null,
                Modifier.size(16.dp)
                    .hoverable(close)
                    .clickable(close, indication = null, onClick = onClose)
            )
        }
    }
}

@Composable
fun Stripe(
    side: DockSide,
    layout: ToolWindowLayout,
    drag: DockDrag,
    onClick: (ToolWindow) -> Unit,
    modifier: Modifier = Modifier
) {
    if (layout.placements.none { it.side == side } && drag.window == null) return
    val buttons = @Composable { secondary: Boolean ->
        layout.group(side, secondary)
            .forEach { key(it) { StripeButton(it, side, layout, drag, onClick) } }
    }
    val placed = Modifier.onPlaced { drag.stripes[side] = it }
    when (side) {
        DockSide.Left -> Row(modifier.fillMaxHeight()) {
            Column(
                placed.width(STRIPE)
                    .fillMaxHeight()
            ) { buttons(false); Spacer(Modifier.weight(1f)); buttons(true) }
            Divider(Orientation.Vertical, Modifier.fillMaxHeight())
        }

        DockSide.Right -> Row(modifier.fillMaxHeight()) {
            Divider(Orientation.Vertical, Modifier.fillMaxHeight())
            Column(
                placed.width(STRIPE)
                    .fillMaxHeight()
            ) { buttons(false); Spacer(Modifier.weight(1f)); buttons(true) }
        }

        DockSide.Bottom -> Column(modifier.fillMaxWidth()) {
            Divider(Orientation.Horizontal, Modifier.fillMaxWidth())
            Row(
                placed.height(STRIPE)
                    .fillMaxWidth()
            ) { buttons(false); Spacer(Modifier.weight(1f)); buttons(true) }
        }
    }
}

@Composable
fun StripeButton(
    window: ToolWindow,
    side: DockSide,
    layout: ToolWindowLayout,
    drag: DockDrag,
    onClick: (ToolWindow) -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val background = when {
        window in layout.visible -> JewelTheme.iconButtonStyle.colors.backgroundSelected
        hovered -> JewelTheme.iconButtonStyle.colors.backgroundHovered
        else -> Color.Transparent
    }
    val (turn, upright) = when (side) {
        DockSide.Left -> Modifier.quarterTurn(clockwise = false) to QUARTER_TURN
        DockSide.Right -> Modifier.quarterTurn(clockwise = true) to -QUARTER_TURN
        DockSide.Bottom -> Modifier to 0f
    }
    StripeLabel(
        window,
        modifier.onPlaced { drag.buttons[window] = it }
            .alpha(if (drag.window == window) DRAGGED_ALPHA else 1f)
            .background(background)
            .hoverable(interaction)
            .dragsToolWindow(window, layout, drag) { drag.buttons[window] }
            .focusProperties { canFocus = false }
            .clickable(interaction, indication = null) { onClick(window) }
            .testTag("stripe.${window.name}")
            .then(turn),
        upright
    )
}

@Composable
fun StripeLabel(window: ToolWindow, modifier: Modifier = Modifier, iconRotation: Float = 0f) {
    val strings = LocalStrings.current
    Row(
        modifier.height(STRIPE)
            .padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = Modifier.size(13.dp)
            .rotate(iconRotation)
        window.layered?.let { Icon(it, null, icon) } ?: Icon(window.icon, null, icon)
        Spacer(Modifier.width(4.dp))
        Text(window.title(strings), fontSize = 12.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
fun DragOverlay(drag: DockDrag, layout: ToolWindowLayout, modifier: Modifier = Modifier) {
    val window = drag.window ?: return
    val target = drag.target
    val mark = drag.markAt(layout)
    val stripe = target?.let { drag.bounds(drag.stripes[it.side]) }
    val dropTarget = JewelTheme.globalColors.outlines.focused
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            if (target == null || mark == null || stripe == null) return@Canvas
            val thickness = 2.dp.toPx()
            if (target.side.vertical) drawRect(
                dropTarget,
                Offset(stripe.left, mark - thickness / 2),
                Size(stripe.width, thickness)
            )
            else drawRect(dropTarget, Offset(mark - thickness / 2, stripe.top), Size(thickness, stripe.height))
        }
        val gap = with(LocalDensity.current) { 12.dp.roundToPx() }
        StripeLabel(
            window,
            Modifier.offset { IntOffset(drag.pointer.x.roundToInt() + gap, drag.pointer.y.roundToInt() + gap) }
                .alpha(DRAG_OVERLAY_ALPHA)
                .background(JewelTheme.popupContainerStyle.colors.background)
                .border(1.dp, JewelTheme.popupContainerStyle.colors.border)
        )
    }
}

@Composable
fun ResizeDivider(orientation: Orientation, onDrag: (Dp) -> Unit, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val drag = rememberDraggableState { with(density) { onDrag(it.toDp()) } }
    val vertical = orientation == Orientation.Vertical
    Box(
        modifier.then(
            if (vertical) Modifier.width(1.dp)
                .fillMaxHeight() else Modifier.height(1.dp)
                .fillMaxWidth()
        )
            .zIndex(1f),
        contentAlignment = Alignment.Center
    ) {
        Divider(orientation, if (vertical) Modifier.fillMaxHeight() else Modifier.fillMaxWidth())
        Box(
            (if (vertical) Modifier.requiredWidth(8.dp)
                .fillMaxHeight() else Modifier.requiredHeight(8.dp)
                .fillMaxWidth())
                .pointerHoverIcon(if (vertical) HorizontalResize else VerticalResize)
                .draggable(drag, if (vertical) GestureOrientation.Horizontal else GestureOrientation.Vertical)
        )
    }
}
