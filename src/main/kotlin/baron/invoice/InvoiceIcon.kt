package baron.invoice

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import baron.invoice.InvoiceIcon.DRAFT_ALPHA
import baron.ui.BaronIcons
import baron.ui.BaronIcons.Edited
import org.jetbrains.jewel.ui.component.Icon

object InvoiceIcon {
    const val DRAFT_ALPHA = 0.5f
}

@Composable
fun InvoiceIcon(inv: InvoiceRow, edited: Boolean, modifier: Modifier = Modifier) {
    val lockHole = Modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val unit = size.width / 16
            val gap = unit / 2
            drawRoundRect(
                Color.Black,
                Offset(10 * unit - gap, 11 * unit - gap),
                Size(6 * unit + 2 * gap, 5 * unit + 2 * gap),
                CornerRadius(unit + gap),
                blendMode = BlendMode.Clear
            )
            drawRoundRect(
                Color.Black,
                Offset(11 * unit - gap, 8 * unit - gap),
                Size(4 * unit + 2 * gap, 4 * unit + 2 * gap),
                CornerRadius(2 * unit + gap),
                blendMode = BlendMode.Clear
            )
        }
    Box(if (inv.draft) modifier.alpha(DRAFT_ALPHA) else modifier) {
        Icon(
            BaronIcons.Invoice,
            null,
            if (inv.frozen) lockHole else Modifier,
            hints = if (edited) arrayOf(Edited) else emptyArray()
        )
        if (inv.frozen) Icon(BaronIcons.Locked, null)
    }
}
