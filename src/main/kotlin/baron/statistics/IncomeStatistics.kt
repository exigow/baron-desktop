package baron.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.language.Strings.Companion.LocalStrings
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.InputFieldState
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.theme.textFieldStyle

@Composable
fun IncomeStatistics(
    income: List<IncomeSeries>?,
    names: List<String>,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val field = JewelTheme.textFieldStyle
    val fieldState = InputFieldState.of(enabled = true)
    val background by field.colors.backgroundFor(fieldState)
    val border by field.colors.borderFor(fieldState)
    val shape = RoundedCornerShape(field.metrics.cornerSize)
    Box(
        modifier.fillMaxSize()
            .focusRequester(focusRequester)
            .focusable(), contentAlignment = Alignment.Center
    ) {
        if (income.isNullOrEmpty()) {
            Text(
                strings.message(if (income == null) "statistics.empty" else "statistics.income.empty"),
                Modifier.padding(16.dp),
                color = JewelTheme.globalColors.text.info,
                textAlign = TextAlign.Center
            )
            return@Box
        }
        Column(
            Modifier.fillMaxSize()
                .padding(12.dp)
        ) {
            FlowRow(
                Modifier.padding(bottom = 8.dp)
                    .testTag("statistics.legend"),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                names.forEachIndexed { index, name ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(10.dp)
                                .background(SeriesColors.of(index, JewelTheme.isDark), RoundedCornerShape(2.dp))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(name, Modifier.widthIn(max = 240.dp), overflow = TextOverflow.Ellipsis, maxLines = 1)
                    }
                }
            }
            income.forEach { series ->
                Text(strings.message("statistics.income.title", "currency" to series.currency), maxLines = 1)
                IncomeChart(
                    series,
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .background(background, shape)
                        .border(field.metrics.borderWidth, border, shape)
                        .testTag("statistics.income.${series.currency}")
                )
            }
        }
    }
}
