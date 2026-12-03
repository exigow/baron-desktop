package baron.invoice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import baron.AppModel
import baron.completion.lookup.LookupElement
import baron.invoice.InvoiceField.Companion.EDITED_DATE
import baron.invoice.InvoiceField.Companion.TYPED_DATE
import baron.language.Strings.Companion.LocalStrings
import baron.navigation.Screen
import baron.sync.SyncStatus
import baron.text.TextCells
import baron.ui.ActionSheet
import baron.ui.Banner
import baron.ui.DatePrompt
import baron.ui.FormField
import baron.ui.RollbackPrompt
import baron.ui.ScreenBar
import baron.ui.SheetAction
import baron.warnings.QuickFix
import java.time.LocalDate

@Composable
fun InvoiceScreen(model: AppModel, inv: InvoiceRow, onSend: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val navigation = model.navigation
    val text = model.edits.text(inv)
    val form = remember(text) { InvoiceForm(text) }
    val enabled = !inv.frozen
    val warnings = model.warningsOf(inv.id, text)
        .groupBy { TextCells.cellOf(text, it.range.start) }
    val completion = model.completion(inv, text)
    var menu by remember { mutableStateOf(false) }
    var rollingBack by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf<InvoiceField?>(null) }

    fun change(changed: String) =
        model.edits.change(inv, changed)

    fun pick(from: InvoiceForm, caret: Int, element: LookupElement) {
        val done = completion.completed(from.text, caret, element, wholeCell = true)
        change(done.text)
        done.client?.let { model.edits.bind(inv, it) }
    }

    fun fix(fix: QuickFix) =
        change(fix.applyFix(text).text)

    @Composable
    fun Field(field: InvoiceField, modifier: Modifier = Modifier, completed: Boolean = false) {
        FormField(
            field.title(strings),
            form.field(field),
            { change(form.withField(field, it)) },
            "invoice.${field.name}",
            modifier,
            enabled = enabled,
            singleLine = field != InvoiceField.Notes,
            warnings = warnings[form.fieldCell(field)].orEmpty(),
            onFix = ::fix,
            suggestions = if (!completed) null else ({
                completion.matches(text, form.fieldEnd(field), explicit = false)
            }),
            onPick = { pick(form, form.fieldEnd(field), it) },
            trailingIcon = if (!field.date || !enabled) null else ({
                IconButton({ picking = field }, Modifier.testTag("invoice.${field.name}.pick")) {
                    Icon(Icons.Filled.DateRange, strings.message("phone.date.pick"))
                }
            })
        )
    }
    Box(modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                Column {
                    ScreenBar(model.title(inv), onBack = { navigation.back() }) {
                        if (model.edited.isNotEmpty()) {
                            IconButton(onSend, Modifier.testTag("invoice.send"), enabled = model.canSend) {
                                Icon(Icons.AutoMirrored.Filled.Send, strings.message("send.action"))
                            }
                        }
                        IconButton({ menu = true }, Modifier.testTag("screen.more")) {
                            Icon(Icons.Filled.MoreVert, strings.message("phone.more"))
                        }
                    }
                    SyncStatus(model.sync, onSetApiKey = { navigation.open(Screen.ApiKey) })
                }
            }
        ) { padding ->
            Column(
                Modifier.padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .testTag("invoice.editor"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (inv.frozen) Banner(strings.dates.frozenInvoice(inv.ksefDate))
                Field(InvoiceField.Number)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field(InvoiceField.IssueDate, Modifier.weight(1f))
                    Field(InvoiceField.SaleDate, Modifier.weight(1f))
                }
                Field(InvoiceField.PaymentDate)
                Field(InvoiceField.Client, completed = true)
                model.client(inv, text)
                    ?.let { client ->
                        TextButton(
                            { navigation.open(Screen.Client(client.id)) },
                            Modifier.testTag("invoice.client.open")
                        ) { Text(strings.message("phone.client.open")) }
                    }
                form.services.forEachIndexed { service, cells ->
                    val padded = form.padded(service)
                    ServiceCard(
                        service,
                        cells,
                        warnings,
                        enabled,
                        onChange = { column, value -> change(form.withService(service, column, value)) },
                        suggestions = { column ->
                            completion.matches(padded.text, padded.serviceEnd(service, column), explicit = false)
                        },
                        onPick = { column, element -> pick(padded, padded.serviceEnd(service, column), element) },
                        onFix = ::fix,
                        onRemove = { change(form.withoutService(service)) },
                        onOpenProduct = model.product(cells.first())
                            ?.let { product -> { navigation.open(Screen.Product(product.id)) } }
                    )
                }
                if (enabled) {
                    OutlinedButton(
                        { change(form.withNewService()) },
                        Modifier.fillMaxWidth()
                            .testTag("invoice.addLine")
                    ) { Text(strings.message("phone.line.add")) }
                }
                Field(InvoiceField.Notes, completed = true)
            }
        }
        if (menu) {
            ActionSheet(
                listOf(
                    SheetAction(strings.message("invoice.duplicate"), "invoice.duplicate") {
                        model.creation.duplicateInvoice(inv)
                    },
                    SheetAction(strings.message("rollback.action"), "invoice.rollback", model.isEdited(inv.id)) {
                        rollingBack = true
                    }
                ),
                onDismiss = { menu = false }
            )
        }
        if (rollingBack) RollbackPrompt(model, inv.id, onClose = { rollingBack = false })
        picking?.let { field ->
            DatePrompt(
                runCatching { LocalDate.parse(form.field(field).trim(), TYPED_DATE) }.getOrNull(),
                onPick = {
                    picking = null
                    change(form.withField(field, it.format(EDITED_DATE)))
                },
                onCancel = { picking = null }
            )
        }
    }
}
