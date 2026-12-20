package baron.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.intellij.platform.icons.AllIconDescriptors
import com.intellij.platform.icons.IconDescriptor
import com.intellij.platform.icons.design.circle
import com.intellij.platform.icons.design.dp
import com.intellij.platform.icons.design.rectangle
import com.intellij.platform.icons.iconDescriptor
import com.intellij.platform.icons.modifiers.IconModifier
import com.intellij.platform.icons.modifiers.cutoutMargin
import com.intellij.platform.icons.modifiers.margin
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.icon.toIconsColor
import org.jetbrains.jewel.ui.icons.AllIconsKeys
import org.jetbrains.jewel.ui.painter.PainterHint
import org.jetbrains.jewel.ui.painter.hints.Stroke
import org.jetbrains.jewel.ui.theme.linkStyle

object BaronIcons {
    val Invoice = AllIconsKeys.FileTypes.Any_type
    val InvoiceFile = invoiceFile(proforma = false, frozen = false)
    val InvoiceFileLocked = invoiceFile(proforma = false, frozen = true)
    val ProformaFile = invoiceFile(proforma = true, frozen = false)
    val ProformaFileLocked = invoiceFile(proforma = true, frozen = true)
    val Client = AllIconsKeys.General.User
    val Product = AllIconsKeys.FileTypes.Any_type
    val CostFile = iconDescriptor { image("icons/costMark.svg", BaronIcons::class.java.classLoader) }
    val Folder = AllIconsKeys.Nodes.Folder
    val Locked = AllIconsKeys.Nodes.Locked
    val Warning = AllIconsKeys.General.Warning
    val QuickFix = AllIconsKeys.Actions.IntentionBulb
    val ToolWindowUsages = AllIconsKeys.Toolwindows.ToolWindowFind
    val ToolWindowStatistics = AllIconsKeys.Toolwindows.ToolWindowProfiler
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
    val Settings = AllIconsKeys.General.Settings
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
    val EditedColor: Color
        @Composable get() = JewelTheme.linkStyle.colors.content
    val Edited: PainterHint
        @Composable get() = Stroke(EditedColor)

    private fun invoiceFile(proforma: Boolean, frozen: Boolean): IconDescriptor =
        iconDescriptor {
            icon(AllIconDescriptors.FileTypes.Any_type)
            if (proforma) image(
                "icons/proformaMark.svg",
                BaronIcons::class.java.classLoader,
                IconModifier.margin(left = 6.dp, top = 7.dp)
            )
            if (frozen) {
                val hole = Color.Transparent.toIconsColor()
                val gap = 0.5.dp
                shape(hole, rectangle(6.dp, 5.dp), IconModifier.margin(left = 10.dp, top = 11.dp).cutoutMargin(gap))
                shape(hole, circle(2.dp), IconModifier.margin(left = 11.dp, top = 8.dp).cutoutMargin(gap))
                icon(AllIconDescriptors.Nodes.Locked)
            }
        }
}
