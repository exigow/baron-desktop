package baron.invoice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import baron.invoice.InvoiceIcon.DRAFT_ALPHA
import baron.ui.BaronIcons
import com.intellij.platform.icons.iconDescriptor
import com.intellij.platform.icons.modifiers.IconModifier
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.icon.stroke

object InvoiceIcon {
    const val DRAFT_ALPHA = 0.5f
}

@Composable
fun InvoiceIcon(inv: InvoiceRow, edited: Boolean, modifier: Modifier = Modifier) {
    val file = when {
        inv.proforma -> if (inv.frozen) BaronIcons.ProformaFileLocked else BaronIcons.ProformaFile
        else -> if (inv.frozen) BaronIcons.InvoiceFileLocked else BaronIcons.InvoiceFile
    }
    val stroke = BaronIcons.EditedColor
    val editedFile = remember(file, stroke) { iconDescriptor { icon(file, IconModifier.stroke(stroke)) } }
    Icon(if (edited) editedFile else file, null, if (inv.draft) modifier.alpha(DRAFT_ALPHA) else modifier)
}
