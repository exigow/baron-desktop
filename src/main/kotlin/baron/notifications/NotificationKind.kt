package baron.notifications

import baron.ui.BaronIcons
import org.jetbrains.jewel.ui.icon.IconKey

enum class NotificationKind(val icon: IconKey) {
    Information(BaronIcons.Information),
    Error(BaronIcons.Error)
}
