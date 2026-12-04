package baron.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import baron.language.Strings.Companion.LocalStrings
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.DefaultButton
import org.jetbrains.jewel.ui.component.OutlinedButton
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.theme.popupContainerStyle

@Composable
fun Prompt(
    title: String,
    description: String?,
    confirm: String,
    canConfirm: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    initialFocus: FocusRequester? = null,
    width: Dp = 420.dp,
    status: String? = null,
    flexibleMinHeight: Dp = 0.dp,
    options: (@Composable () -> Unit)? = null,
    flexible: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val strings = LocalStrings.current
    val confirmButton = remember { FocusRequester() }
    val cancelButton = remember { FocusRequester() }
    var focusedButton by remember { mutableStateOf<FocusRequester?>(null) }
    Popup(
        properties = PopupProperties(focusable = true),
        onKeyEvent = {
            if (it.type != KeyEventType.KeyDown) return@Popup false
            when (it.key) {
                Key.Escape -> onCancel()
                Key.Enter, Key.NumPadEnter -> if (canConfirm) onConfirm()
                Key.DirectionLeft ->
                    if (focusedButton == cancelButton && canConfirm) confirmButton.requestFocus()
                    else return@Popup false

                Key.DirectionRight ->
                    if (focusedButton == confirmButton) cancelButton.requestFocus()
                    else return@Popup false

                else -> return@Popup false
            }
            true
        }
    ) {
        Box(
            modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = if (JewelTheme.isDark) 0.45f else 0.25f))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier.widthIn(max = width)
                    .fillMaxWidth()
                    .background(JewelTheme.popupContainerStyle.colors.background)
                    .border(1.dp, JewelTheme.popupContainerStyle.colors.border)
                    .padding(16.dp)
            ) {
                SelectionContainer {
                    Column {
                        Text(title, fontWeight = FontWeight.Bold)
                        if (description != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(description, color = JewelTheme.globalColors.text.info)
                        }
                    }
                }
                BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                    val available = constraints.maxHeight
                    Layout(
                        {
                            Column { content() }
                            Column { flexible?.invoke(this) }
                        },
                        Modifier.verticalScroll(rememberScrollState())
                    ) { (fixed, shrinking), constraints ->
                        val loose = constraints.copy(minHeight = 0)
                        val top = fixed.measure(loose)
                        val rest = (available - top.height).coerceAtLeast(flexibleMinHeight.roundToPx())
                        val bottom = shrinking.measure(loose.copy(maxHeight = rest))
                        layout(constraints.maxWidth, top.height + bottom.height) {
                            top.place(0, 0)
                            bottom.place(0, top.height)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                fun Modifier.button(requester: FocusRequester) =
                    focusRequester(requester).onFocusChanged {
                        if (it.isFocused) focusedButton = requester else if (focusedButton == requester) focusedButton =
                            null
                    }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    options?.invoke()
                    Text(status.orEmpty(), Modifier.weight(1f), color = JewelTheme.globalColors.text.info)
                    DefaultButton(
                        onConfirm,
                        Modifier.button(confirmButton)
                            .testTag("prompt.confirm"),
                        enabled = canConfirm
                    ) {
                        Text(confirm)
                    }
                    OutlinedButton(
                        onCancel,
                        Modifier.button(cancelButton)
                            .testTag("prompt.cancel")
                    ) {
                        Text(
                            strings.message(
                                "button.cancel"
                            )
                        )
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) { (initialFocus ?: confirmButton).requestFocus() }
}
