package baron.product

import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import baron.editor.fields.FieldsEditor
import baron.editor.tabs.EditorTabs
import baron.language.Strings.Companion.LocalStrings
import baron.product.ProductDetails.PRODUCT_LINES
import baron.product.ProductDetails.productText
import baron.warnings.Warning

@Composable
fun ProductDetailsEditor(
    product: ProductRow,
    edits: ProductEdits,
    warningsOf: (Any, String) -> List<Warning>,
    tabs: EditorTabs,
    focusRequester: FocusRequester
) {
    val strings = LocalStrings.current
    FieldsEditor(
        ProductTab(product.id), PRODUCT_LINES.map { line -> line.map { it.title(strings) } }, { edits.text(product) },
        productText(product), { edits.change(product, it) }, warningsOf, tabs, focusRequester, "product.editor"
    )
}
