package baron.notifications

import androidx.compose.runtime.mutableStateListOf
import baron.language.Strings

class Notifications {
    val shown = mutableStateListOf<Notification>()

    fun info(title: Strings.() -> String, content: (Strings.() -> String)? = null) =
        add(Notification(NotificationKind.Information, title, content))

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
