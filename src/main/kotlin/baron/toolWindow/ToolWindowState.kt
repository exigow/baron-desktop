package baron.toolWindow

import baron.toolWindow.dock.DockSide
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ToolWindowState(
    @SerialName("id")
    val window: ToolWindow? = null,
    val side: DockSide? = null,
    val secondary: Boolean? = null,
    val visible: Boolean? = null
)
