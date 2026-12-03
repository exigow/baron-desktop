package baron.statistics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import baron.AppModel
import baron.client.ClientTab
import baron.language.Strings.Companion.LocalStrings
import baron.product.ProductTab
import baron.statistics.IncomeSeries.Companion.clientIncome
import baron.statistics.IncomeSeries.Companion.productIncome
import baron.ui.EmptyState
import baron.ui.ScreenBar
import java.time.YearMonth

@Composable
fun StatisticsScreen(model: AppModel, target: Any, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val income = when (target) {
        is ClientTab -> clientIncome(model.invoices, listOf(setOf(target.id)), YearMonth.now())
        is ProductTab -> productIncome(
            model.invoices,
            listOf(setOfNotNull(model.productsById[target.id]?.line?.name)),
            YearMonth.now()
        )

        else -> emptyList()
    }
    Scaffold(
        modifier,
        topBar = {
            ScreenBar(
                "${strings.message("statistics.title")}: ${model.titleOf(target)}",
                onBack = { model.navigation.back() }
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            if (income.isEmpty()) {
                EmptyState(strings.message("statistics.income.empty"))
                return@Column
            }
            for (series in income) {
                Text(
                    strings.message("statistics.income.title", "currency" to series.currency),
                    style = MaterialTheme.typography.titleSmall
                )
                IncomeBars(
                    series,
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("statistics.income.${series.currency}")
                )
            }
        }
    }
}
