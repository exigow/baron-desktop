package baron.notifications

import baron.language.Strings

class NotificationAction(
    val label: Strings.() -> String,
    val onClick: () -> Unit
)
