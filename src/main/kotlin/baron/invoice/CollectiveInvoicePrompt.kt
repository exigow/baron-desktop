package baron.invoice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.invoice.CollectiveInvoicePrompt.CLIENTS_HEIGHT
import baron.invoice.CollectiveInvoicePrompt.CLIENTS_MIN_HEIGHT
import baron.invoice.CollectiveInvoicePrompt.CLIENT_ROW_HEIGHT
import baron.invoice.CollectiveInvoicePrompt.date
import baron.invoice.CollectiveInvoicePrompt.issued
import baron.invoice.InvoiceField.Companion.EDITED_DATE
import baron.invoice.InvoiceField.Companion.TYPED_DATE
import baron.invoice.InvoiceText.INVOICE_LINES
import baron.invoice.InvoiceText.invoiceClientOf
import baron.invoice.InvoiceText.serviceLines
import baron.language.Strings.Companion.LocalStrings
import baron.ui.Prompt
import baron.util.PolishOrder
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.Outline
import org.jetbrains.jewel.ui.component.CheckboxRow
import org.jetbrains.jewel.ui.component.InputFieldState
import org.jetbrains.jewel.ui.component.Link
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextField
import org.jetbrains.jewel.ui.component.VerticallyScrollableContainer
import org.jetbrains.jewel.ui.theme.scrollbarStyle
import org.jetbrains.jewel.ui.theme.textFieldStyle
import java.time.LocalDate
import java.time.YearMonth

object CollectiveInvoicePrompt {
    val CLIENT_ROW_HEIGHT = 24.dp
    val CLIENTS_HEIGHT = CLIENT_ROW_HEIGHT * CLIENT_ROWS
    val CLIENTS_MIN_HEIGHT = CLIENT_ROW_HEIGHT * LABEL_AND_MIN_CLIENT_ROWS
    private const val CLIENT_ROWS = 10
    private const val LABEL_AND_MIN_CLIENT_ROWS = 3.5f
    private val DATES_ROW = INVOICE_LINES.indexOfFirst { InvoiceField.IssueDate in it }
    private val ISSUE_DATE_CELL = INVOICE_LINES[DATES_ROW].indexOf(InvoiceField.IssueDate)

    fun date(edited: String) =
        runCatching { LocalDate.parse(edited.trim(), TYPED_DATE) }.getOrNull()

    fun issueDate(text: String) =
        date(
            text.split('\n')
                .getOrElse(DATES_ROW) { "" }
                .split('\t')
                .getOrElse(ISSUE_DATE_CELL) { "" })

    fun issued(texts: List<String>, from: LocalDate, to: LocalDate) =
        texts.mapNotNull { text ->
            issueDate(text)?.takeIf { it in from..to }
                ?.let { it to text }
        }
            .sortedBy { it.first }
            .map { it.second }

    fun rows(texts: List<String>) =
        texts.flatMap(::serviceLines)
            .filter { it.isNotBlank() }
            .sortedWith(compareBy(PolishOrder) {
                it.substringBefore('\t')
                    .trim()
            })
            .ifEmpty { listOf("") }
}

@Composable
fun CollectiveInvoicePrompt(
    proformas: List<String>,
    period: ClosedRange<LocalDate>,
    onCreate: (from: LocalDate, to: LocalDate, clients: List<String>) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var from by remember { mutableStateOf(period.start) }
    var to by remember { mutableStateOf(period.endInclusive) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var shown by remember {
        mutableStateOf(
            YearMonth.from(period.start)
                .minusMonths(1)
        )
    }

    fun entered(date: LocalDate) =
        TextFieldValue(date.format(EDITED_DATE))

    var enteredFrom by remember { mutableStateOf(entered(from)) }
    var enteredTo by remember { mutableStateOf(entered(to)) }
    fun show(day: LocalDate) {
        if (YearMonth.from(day) !in shown..shown.plusMonths(1)) shown = YearMonth.from(day)
    }

    val counts = remember(proformas, from, to) {
        issued(proformas, from, to).map(::invoiceClientOf)
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
    }
    val clients = remember(counts) {
        counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy(PolishOrder) { it.key })
    }
    val checked = clients.map { it.key }
        .filter { it in selected }
    val style = JewelTheme.textFieldStyle
    val state = InputFieldState.of(enabled = true)
    val background by style.colors.backgroundFor(state)
    val border by style.colors.borderFor(state)
    val shape = RoundedCornerShape(style.metrics.cornerSize)
    Prompt(
        strings.message("collective.invoice.title"),
        null,
        strings.message("button.create"),
        checked.isNotEmpty(),
        { onCreate(from, to, checked) },
        onCancel,
        modifier,
        width = 540.dp,
        flexibleMinHeight = CLIENTS_MIN_HEIGHT,
        flexible = {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    strings.message("collective.invoice.clients"),
                    Modifier.weight(1f),
                    color = JewelTheme.globalColors.text.info
                )
                val selectable = checked.size < clients.size
                if (selectable) {
                    Link(
                        strings.message("collective.invoice.select.all"),
                        { selected = clients.map { it.key }.toSet() },
                        Modifier.testTag("collective.selectAll")
                    )
                }
                if (selectable && checked.isNotEmpty()) Spacer(Modifier.width(12.dp))
                if (checked.isNotEmpty()) {
                    Link(
                        strings.message("collective.invoice.deselect.all"),
                        { selected = emptySet() },
                        Modifier.testTag("collective.deselectAll")
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val scroll = rememberScrollState()
            VerticallyScrollableContainer(
                Modifier.fillMaxWidth()
                    .weight(1f, fill = false)
                    .background(background, shape)
                    .border(style.metrics.borderWidth, border, shape)
                    .padding(style.metrics.borderWidth)
                    .height(CLIENTS_HEIGHT)
                    .testTag("collective.clients"),
                scrollState = scroll
            ) {
                val scrollbar =
                    if (scroll.canScrollForward || scroll.canScrollBackward) {
                        JewelTheme.scrollbarStyle.scrollbarVisibility.trackThicknessExpanded
                    } else {
                        0.dp
                    }
                Column(
                    Modifier.padding(end = scrollbar)
                        .padding(vertical = 4.dp)
                ) {
                    clients.forEach { (client, count) ->
                        CheckboxRow(
                            checked = client in selected,
                            onCheckedChange = { selected = if (it) selected + client else selected - client },
                            modifier = Modifier.fillMaxWidth()
                                .height(CLIENT_ROW_HEIGHT)
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(client, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(count.toString(), color = JewelTheme.globalColors.text.info)
                        }
                    }
                }
            }
        }
    ) {
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(strings.message("collective.invoice.from"), color = JewelTheme.globalColors.text.info)
                Spacer(Modifier.height(4.dp))
                TextField(
                    enteredFrom,
                    {
                        enteredFrom = it
                        date(it.text)?.takeIf { day -> day <= to }
                            ?.let { day -> from = day; show(day) }
                    },
                    Modifier.fillMaxWidth()
                        .testTag("collective.from"),
                    outline = if (date(enteredFrom.text) == from) Outline.None else Outline.Error
                )
            }
            Column(Modifier.weight(1f)) {
                Text(strings.message("collective.invoice.to"), color = JewelTheme.globalColors.text.info)
                Spacer(Modifier.height(4.dp))
                TextField(
                    enteredTo,
                    {
                        enteredTo = it
                        date(it.text)?.takeIf { day -> day >= from }
                            ?.let { day -> to = day; show(day) }
                    },
                    Modifier.fillMaxWidth()
                        .testTag("collective.to"),
                    outline = if (date(enteredTo.text) == to) Outline.None else Outline.Error
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        PeriodCalendar(shown, from..to, { shown = it }, { start, end ->
            from = minOf(start, end)
            to = maxOf(start, end)
            enteredFrom = entered(from)
            enteredTo = entered(to)
        })
    }
}
