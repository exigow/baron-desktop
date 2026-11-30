package baron.ui

import androidx.compose.runtime.Composable
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.icon.PathIconKey
import org.jetbrains.jewel.ui.icons.AllIconsKeys
import org.jetbrains.jewel.ui.painter.PainterHint
import org.jetbrains.jewel.ui.painter.hints.Stroke
import org.jetbrains.jewel.ui.theme.linkStyle

object BaronIcons {
    val Invoice = AllIconsKeys.FileTypes.Any_type
    val Client = AllIconsKeys.General.User
    val Product = AllIconsKeys.FileTypes.Any_type
    val Folder = AllIconsKeys.Nodes.Folder
    val Locked = AllIconsKeys.Nodes.Locked
    val Warning = AllIconsKeys.General.Warning
    val QuickFix = AllIconsKeys.Actions.IntentionBulb
    val ToolWindowUsages = AllIconsKeys.Toolwindows.ToolWindowFind
    val ToolWindowStatistics = PathIconKey("icons/statistics.svg", BaronIcons::class.java)
    val ToolWindowWarnings = AllIconsKeys.Toolwindows.ToolWindowProblemsEmpty
    val New = AllIconsKeys.General.Add
    val Copy = AllIconsKeys.Actions.Copy
    val FindUsages = AllIconsKeys.Actions.Find
    val ShowStatistics = ToolWindowStatistics
    val Rollback = AllIconsKeys.Actions.Rollback
    val Send = AllIconsKeys.Vcs.Push
    val Search = AllIconsKeys.Actions.Search
    val Show = AllIconsKeys.Actions.Show
    val Locate = AllIconsKeys.General.Locate
    val ExpandAll = AllIconsKeys.Actions.Expandall
    val CollapseAll = AllIconsKeys.Actions.Collapseall
    val Dropdown = AllIconsKeys.General.ChevronDown
    val Options = AllIconsKeys.General.GearPlain
    val More = AllIconsKeys.Actions.More
    val Checked = AllIconsKeys.Actions.Checked
    val Hide = AllIconsKeys.General.HideToolWindow
    val Close = AllIconsKeys.Actions.Close
    val CloseTab = AllIconsKeys.General.CloseSmall
    val CloseTabHovered = AllIconsKeys.General.CloseSmallHovered
    val Previous = AllIconsKeys.General.ChevronLeft
    val Next = AllIconsKeys.General.ChevronRight
    val Valid = AllIconsKeys.General.InspectionsOK
    val Information = AllIconsKeys.General.BalloonInformation
    val Error = AllIconsKeys.General.BalloonError
    val Edited: PainterHint
        @Composable get() = Stroke(JewelTheme.linkStyle.colors.content)
}
