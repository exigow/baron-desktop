package baron.invoice

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import baron.editor.editorTextStyle
import baron.invoice.InvoiceField.Companion.EDITED_DATE
import baron.invoice.InvoiceText.QUANTITY_COLUMN
import baron.invoice.InvoiceText.SHOP_COLUMN
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.InvoiceText.serviceLines
import baron.invoice.ShoppingListPrompt.LIST_HEIGHT
import baron.invoice.ShoppingListPrompt.listText
import baron.language.Strings.Companion.LocalStrings
import baron.ui.ListBox
import baron.ui.Prompt
import baron.ui.Wizard
import baron.util.PolishOrder
import org.jetbrains.jewel.ui.component.Text
import java.time.LocalDate

object ShoppingListPrompt {
    val LIST_HEIGHT = 240.dp

    fun listText(texts: List<String>, noShop: String): String =
        texts.flatMap(::serviceLines)
            .map { line ->
                line.split('\t')
                    .map { it.trim() }
            }
            .filter { it.first().isNotEmpty() }
            .groupBy { it.getOrElse(SHOP_COLUMN) { "" } }
            .entries
            .sortedWith(compareBy<Map.Entry<String, *>> { it.key.isEmpty() }.thenBy(PolishOrder) { it.key })
            .withIndex()
            .joinToString("\n\n") { (index, group) ->
                val items = group.value.map { cells ->
                    listOf(0, QUANTITY_COLUMN, UNIT_COLUMN).mapNotNull(cells::getOrNull)
                        .filter { it.isNotEmpty() }
                        .joinToString(" ")
                }
                (listOf("${index + 1}. ${group.key.ifEmpty { noShop }}") + items).joinToString("\n")
            }
}

@Composable
fun ShoppingListPrompt(
    texts: List<String>,
    day: LocalDate,
    total: Int,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val list = remember(texts, day, total, strings) {
        val header = strings.message("shopping.list.header", "date" to day.format(EDITED_DATE))
        val partial = strings.message("shopping.list.partial", "count" to texts.size, "total" to total)
        val items = listText(texts, strings.message("shopping.list.no.shop"))
        if (items.isEmpty()) "" else (if (texts.size < total) "$header $partial" else header) + "\n\n" + items
    }
    Prompt(
        strings.message("shopping.list.title"),
        null,
        strings.message("shopping.list.save"),
        list.isNotEmpty(),
        { onSave(list) },
        onCancel,
        modifier,
        width = Wizard.WIDTH,
        flexibleMinHeight = Wizard.MIN_RESULT_HEIGHT,
        flexible = {
            Spacer(Modifier.height(12.dp))
            ListBox(
                Modifier.weight(1f, fill = false)
                    .height(LIST_HEIGHT)
            ) { SelectionContainer { Text(list, Modifier.padding(horizontal = 8.dp), style = editorTextStyle()) } }
        }
    )
}
