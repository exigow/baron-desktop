package baron.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import baron.text.TextCells
import baron.warnings.Warning

object EntityFields {
    const val FIELDS_PER_ROW = 2
}

@Composable
fun EntityFields(
    titles: List<List<String>>,
    text: String,
    onChange: (String) -> Unit,
    warnings: List<Warning>,
    tag: String,
    numeric: Set<String>,
    modifier: Modifier = Modifier
) {
    val found = warnings.groupBy { TextCells.cellOf(text, it.range.start) }
    titles.forEachIndexed { row, line ->
        line.withIndex()
            .chunked(EntityFields.FIELDS_PER_ROW)
            .forEach { shown ->
                Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((column, title) in shown) {
                        FormField(
                            title,
                            TextCells.cell(text, row, column),
                            { onChange(TextCells.withCell(text, row, column, it, line.size)) },
                            "$tag.$row.$column",
                            Modifier.weight(1f),
                            numeric = title in numeric,
                            warnings = found[row to column].orEmpty()
                        )
                    }
                }
            }
    }
}
