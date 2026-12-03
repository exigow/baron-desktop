package baron.product

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import baron.AppModel
import baron.completion.CompletionFilter.matchedChars
import baron.invoice.InvoiceText.money
import baron.language.Strings.Companion.LocalStrings
import baron.navigation.Screen
import baron.ui.EditedDot

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProductList(
    model: AppModel,
    products: List<ProductRow>,
    search: String,
    onActions: (ProductRow) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val shown = remember(products, search, strings) {
        products.filter { search.isBlank() || matchedChars(model.productEdits.title(it, strings), search) != null }
    }
    LazyColumn(
        modifier.fillMaxSize()
            .testTag("products")
    ) {
        items(shown, key = { it.id }) { product ->
            val tab = ProductTab(product.id)
            val line = product.line
            val details = listOf("${money(line.unitNet)} / ${line.unit}", "${line.taxSymbol}%")
                .joinToString(", ")
            ListItem(
                modifier = Modifier.combinedClickable(
                    onClick = { model.navigation.open(Screen.Product(product.id)) },
                    onLongClick = { onActions(product) }
                )
                    .testTag("product.row"),
                supportingContent = { Text(details, maxLines = 1) },
                leadingContent = { EditedDot(model.isEdited(tab), error = false) },
                trailingContent = model.productCounts[line.name]?.let { count -> ({ Text(count.toString()) }) }
            ) { Text(model.productEdits.title(product, strings), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}
