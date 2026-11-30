package baron.product

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import baron.ui.BaronIcons
import baron.ui.BaronIcons.Edited
import org.jetbrains.jewel.ui.component.Icon

@Composable
fun ProductIcon(edited: Boolean, modifier: Modifier = Modifier) =
    Icon(BaronIcons.Product, null, modifier, hints = if (edited) arrayOf(Edited) else emptyArray())
