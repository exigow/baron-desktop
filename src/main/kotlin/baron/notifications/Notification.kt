package baron.notifications

import baron.language.Strings

class Notification(
    val kind: NotificationKind, val title: Strings.() -> String, val content: (Strings.() -> String)?,
    val actions: List<NotificationAction> = emptyList()
)
