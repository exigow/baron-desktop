package baron.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.language.Strings
import baron.language.Strings.Companion.LocalStrings
import baron.ui.BaronIcons
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.Link
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.theme.popupContainerStyle

class Notifications {
    val shown = mutableStateListOf<Notification>()

    fun info(
        title: Strings.() -> String,
        actions: List<NotificationAction> = emptyList(),
        content: (Strings.() -> String)? = null
    ) =
        add(Notification(NotificationKind.Information, title, content, actions))

    fun error(
        title: Strings.() -> String,
        actions: List<NotificationAction> = emptyList(),
        content: Strings.() -> String
    ) =
        add(Notification(NotificationKind.Error, title, content, actions))

    fun close(notification: Notification) {
        shown -= notification
    }

    private fun add(notification: Notification) {
        shown += notification
        while (shown.size > MAX_NOTIFICATIONS) shown.removeAt(0)
    }

    companion object {
        const val MAX_NOTIFICATIONS = 4
    }
}

@Composable
fun NotificationBalloons(notifications: Notifications, modifier: Modifier = Modifier) {
    Column(modifier.width(360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (notification in notifications.shown) {
            key(notification) { Balloon(notification, onClose = { notifications.close(notification) }) }
        }
    }
}

@Composable
fun Balloon(notification: Notification, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(4.dp)
    val swallowClicks = Modifier.pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
    Box(
        modifier.fillMaxWidth()
            .shadow(8.dp, shape)
            .clip(shape)
            .background(JewelTheme.popupContainerStyle.colors.background)
            .border(1.dp, JewelTheme.popupContainerStyle.colors.border, shape)
            .hoverable(interaction)
            .then(swallowClicks)
    ) {
        Row(Modifier.padding(start = 10.dp, top = 10.dp, end = 28.dp, bottom = 12.dp)) {
            Icon(notification.kind.icon, null, Modifier.padding(end = 8.dp))
            Column {
                SelectionContainer {
                    Column {
                        Text(notification.title(strings), fontWeight = FontWeight.Bold)
                        notification.content?.let { content ->
                            Spacer(Modifier.height(4.dp))
                            Text(content(strings), maxLines = 6, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (notification.actions.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        for (action in notification.actions) {
                            Link(action.label(strings), onClick = { onClose(); action.onClick() })
                        }
                    }
                }
            }
        }
        if (hovered) {
            Icon(
                BaronIcons.Close, null,
                Modifier.align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .clickable(onClick = onClose)
            )
        }
    }
}
