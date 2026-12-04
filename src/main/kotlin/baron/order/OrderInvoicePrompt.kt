package baron.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.client.ClientRow
import baron.completion.Completion.Companion.LOOKUP_ROWS
import baron.completion.CompletionFilter.completionMatches
import baron.completion.lookup.CompletionLookup
import baron.completion.lookup.LookupElement
import baron.completion.lookup.LookupPosition
import baron.completion.lookup.LookupSelection
import baron.editor.EditorLink
import baron.editor.editorTextStyle
import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.language.Strings.Companion.LocalStrings
import baron.order.OrderInvoicePrompt.BLANKS
import baron.order.OrderInvoicePrompt.BOUGHT_WIDTH
import baron.order.OrderInvoicePrompt.COLUMN_WIDTHS
import baron.order.OrderInvoicePrompt.LOG
import baron.order.OrderInvoicePrompt.ORDER_HEIGHT
import baron.order.OrderInvoicePrompt.ROWS_HEIGHT
import baron.order.OrderInvoicePrompt.ROW_HEIGHT
import baron.ui.BaronIcons
import baron.ui.ListBox
import baron.ui.Wizard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.LocalDate
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.CheckboxRow
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextArea
import org.jetbrains.jewel.ui.component.TextField

object OrderInvoicePrompt {
    val ROW_HEIGHT = 24.dp
    val ROWS_HEIGHT = ROW_HEIGHT * SHOWN_ROWS
    val ORDER_HEIGHT = 120.dp
    val COLUMN_WIDTHS = listOf(0.dp, 56.dp, 48.dp)
    val BOUGHT_WIDTH = 96.dp
    val BLANKS = Regex("\\s+")
    val LOG: Logger = LoggerFactory.getLogger(OrderInvoicePrompt::class.java)
    private const val SHOWN_ROWS = 9
}

@Composable
fun OrderInvoicePrompt(
    clients: List<LookupElement>,
    rowsFor: (ClientRow?) -> OrderRows,
    today: LocalDate,
    onCreate: (client: ClientRow?, typedClient: String, proforma: Boolean, rows: List<OrderRow>) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var enteredClient by remember { mutableStateOf(TextFieldValue()) }
    var picked by remember { mutableStateOf<ClientRow?>(null) }
    var looking by remember { mutableStateOf(false) }
    var proforma by remember { mutableStateOf(false) }
    val order = rememberTextFieldState()
    val orderText = order.text.toString()
    var clientHeight by remember { mutableIntStateOf(0) }
    val clientField = remember { FocusRequester() }
    val orderField = remember { FocusRequester() }
    val lookup = remember(enteredClient.text) { LookupSelection(LOOKUP_ROWS) }
    val offered = remember(clients, enteredClient.text, looking) {
        if (looking) completionMatches(clients, enteredClient.text) else emptyList()
    }
    val client = picked
        ?: clients.singleOrNull { it.lookupString == enteredClient.text.trim() }?.target as? ClientRow
    val reader = remember(rowsFor, client) { rowsFor(client) }
    val read by produceState(Triple(reader, "", emptyList<OrderRow>()), reader, orderText) {
        val text = orderText
        val rows = withContext(Dispatchers.Default) {
            runCatching { reader.of(text) }
                .onFailure { LOG.error("Could not read the order", it) }
                .getOrDefault(emptyList())
        }
        value = Triple(reader, text, rows)
    }
    val rows = read.third
    val canCreate = read.first === reader && read.second == orderText && rows.isNotEmpty()
    fun create() {
        onCreate(client, enteredClient.text.replace(BLANKS, " ").trim(), proforma, rows)
    }

    fun pick(element: LookupElement) {
        enteredClient = TextFieldValue(element.lookupString, TextRange(element.lookupString.length))
        picked = element.target as? ClientRow
        looking = false
        orderField.requestFocus()
    }

    val clientKeys = Modifier.onPreviewKeyEvent {
        if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when {
            offered.isEmpty() -> (it.key == Key.DirectionDown).also { down -> if (down) looking = true }
            it.key == Key.Escape -> {
                looking = false
                true
            }

            it.key == Key.Enter || it.key == Key.NumPadEnter || it.key == Key.Tab -> {
                pick(offered[lookup.selected.coerceIn(0, offered.lastIndex)])
                true
            }

            else -> lookup.navigate(it.key, offered.size)
        }
    }
    val orderKeys = Modifier.onPreviewKeyEvent {
        val confirmed = it.type == KeyEventType.KeyDown && it.isCtrlPressed &&
            (it.key == Key.Enter || it.key == Key.NumPadEnter)
        if (confirmed && canCreate) create()
        confirmed
    }
    val style = editorTextStyle()
    val measurer = rememberTextMeasurer()
    val glyph = remember(measurer, style) { measurer.measure("0", style) }
    val charWidth = glyph.getHorizontalPosition(1, usePrimaryDirection = true)
    Wizard(
        strings.message("order.invoice.title"),
        canCreate,
        ::create,
        onCancel,
        modifier = modifier,
        initialFocus = clientField,
        options = {
            CheckboxRow(
                checked = proforma,
                onCheckedChange = { proforma = it },
                modifier = Modifier.testTag("order.proforma")
            ) { Text(strings.message("order.invoice.proforma")) }
        },
        result = {
            Spacer(Modifier.height(12.dp))
            Text(strings.message("order.invoice.lines"), color = JewelTheme.globalColors.text.info)
            Spacer(Modifier.height(4.dp))
            ListBox(
                Modifier.weight(1f, fill = false)
                    .height(ROWS_HEIGHT)
                    .testTag("order.rows")
            ) {
                rows.forEach { row ->
                    Row(
                        Modifier.fillMaxWidth()
                            .height(ROW_HEIGHT)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val cells = row.cells.take(COLUMN_WIDTHS.size)
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                cells.first(),
                                Modifier.weight(1f, fill = false),
                                style = style,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (row.known) Icon(BaronIcons.Valid, null, Modifier.size(EditorLink.ICON_SIZE))
                        }
                        cells.drop(1).forEachIndexed { index, cell ->
                            val c = index + 1
                            Text(
                                cell,
                                Modifier.width(COLUMN_WIDTHS[c]),
                                style = style,
                                textAlign = if (SERVICE_COLUMNS[c].numeric) TextAlign.End else TextAlign.Start,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            row.boughtOn?.let { strings.dates.daysAgo(it, today) }
                                .orEmpty(),
                            Modifier.width(BOUGHT_WIDTH),
                            color = JewelTheme.globalColors.text.info,
                            style = style,
                            textAlign = TextAlign.End,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    ) {
        Spacer(Modifier.height(12.dp))
        Text(strings.message("invoice.field.client"), color = JewelTheme.globalColors.text.info)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.onSizeChanged { clientHeight = it.height }) {
            TextField(
                enteredClient,
                {
                    if (it.text != enteredClient.text) {
                        picked = null
                        looking = true
                    }
                    enteredClient = it
                },
                Modifier.fillMaxWidth()
                    .focusRequester(clientField)
                    .onFocusChanged { focus -> if (!focus.hasFocus) looking = false }
                    .then(clientKeys)
                    .testTag("order.client"),
                textStyle = style
            )
            if (offered.isNotEmpty()) {
                CompletionLookup(
                    offered,
                    enteredClient.text,
                    lookup.selected.coerceIn(0, offered.lastIndex),
                    lookup.list,
                    LookupPosition(0, 0, clientHeight),
                    style,
                    charWidth,
                    onPick = ::pick,
                    onDismiss = { looking = false }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(strings.message("order.invoice.text"), color = JewelTheme.globalColors.text.info)
        Spacer(Modifier.height(4.dp))
        TextArea(
            order,
            Modifier.fillMaxWidth()
                .height(ORDER_HEIGHT)
                .focusRequester(orderField)
                .then(orderKeys)
                .testTag("order.text"),
            placeholder = { Text(strings.message("order.invoice.hint")) },
            textStyle = style
        )
    }
}
