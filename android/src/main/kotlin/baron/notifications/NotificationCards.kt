package baron.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.language.Strings.Companion.LocalStrings

@Composable
fun NotificationCards(notifications: Notifications, modifier: Modifier = Modifier) {
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (notification in notifications.shown) {
            key(notification) { NotificationCard(notification, onClose = { notifications.close(notification) }) }
        }
    }
}

@Composable
fun NotificationCard(notification: Notification, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val error = notification.kind == NotificationKind.Error
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier.fillMaxWidth()
            .testTag("notification"),
        shape = MaterialTheme.shapes.medium,
        color = if (error) colors.error else colors.inverseSurface,
        contentColor = if (error) colors.onError else colors.inverseOnSurface,
        shadowElevation = 6.dp
    ) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(notification.title(strings), style = MaterialTheme.typography.titleSmall)
                notification.content?.let {
                    Text(
                        it(strings),
                        Modifier.padding(top = 4.dp),
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (action in notification.actions) {
                        TextButton({
                            onClose()
                            action.onClick()
                        }, Modifier.testTag("notification.action")) { Text(action.label(strings)) }
                    }
                }
            }
            IconButton(onClose, Modifier.testTag("notification.close")) {
                Icon(Icons.Filled.Close, strings.message("toolwindow.hide"))
            }
        }
    }
}
