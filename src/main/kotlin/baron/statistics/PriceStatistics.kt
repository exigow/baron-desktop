package baron.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import baron.cost.price.PriceSummary
import baron.language.Strings.Companion.LocalStrings
import baron.ui.timeUntil
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.DefaultInformationBanner
import org.jetbrains.jewel.ui.component.InputFieldState
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.theme.textFieldStyle
import java.time.Instant
import java.time.YearMonth

@Composable
fun PriceStatistics(
    prices: PriceSummary?,
    name: String,
    loading: Boolean,
    loaded: Int,
    pending: Int,
    resumesAt: Instant?,
    until: YearMonth,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val now = timeUntil(resumesAt)
    val field = JewelTheme.textFieldStyle
    val fieldState = InputFieldState.of(enabled = true)
    val background by field.colors.backgroundFor(fieldState)
    val border by field.colors.borderFor(fieldState)
    val shape = RoundedCornerShape(field.metrics.cornerSize)
    Column(modifier.fillMaxSize()) {
        if (pending > 0) DefaultInformationBanner(Modifier.fillMaxWidth(), icon = null) {
            Text(
                PriceFacts.partial(loaded, pending, resumesAt, now, strings),
                Modifier.testTag("statistics.prices.partial"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            Modifier.weight(1f)
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .focusable(), contentAlignment = Alignment.Center
        ) {
            if (prices == null) {
                Text(
                    strings.message(if (loading) "cost.items.loading" else "statistics.prices.empty"),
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
                Row(
                    Modifier.padding(bottom = 8.dp)
                        .testTag("statistics.legend"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(10.dp)
                            .background(SeriesColors.of(0, JewelTheme.isDark), RoundedCornerShape(2.dp))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(name, Modifier.widthIn(max = 240.dp), overflow = TextOverflow.Ellipsis, maxLines = 1)
                }
                Text(
                    strings.message(
                        "statistics.prices.title", "currency" to prices.product.currency, "unit" to prices.product.unit
                    ),
                    maxLines = 1
                )
                PriceChart(
                    prices.points,
                    until,
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .background(background, shape)
                        .border(field.metrics.borderWidth, border, shape)
                        .testTag("statistics.prices.chart")
                )
            }
        }
    }
}
