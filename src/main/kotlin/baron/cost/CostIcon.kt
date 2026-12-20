package baron.cost

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import baron.invoice.InvoiceIcon.DRAFT_ALPHA
import baron.ui.BaronIcons
import org.jetbrains.jewel.ui.component.Icon

@Composable
fun CostIcon(cost: CostRow?, modifier: Modifier = Modifier) =
    Icon(BaronIcons.CostFile, null, if (cost?.pending == true) modifier.alpha(DRAFT_ALPHA) else modifier)
