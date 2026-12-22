package baron.statistics

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.cost.price.PricePoint
import baron.cost.price.PriceSummary
import baron.editor.editorBackground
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
    prices: List<PriceSummary>?,
    sellers: Map<String, String>,
    loading: Boolean,
    loaded: Int,
    pending: Int,
    selected: Int,
    resumesAt: Instant?,
    until: YearMonth,
    focusRequester: FocusRequester,
    sources: (PricePoint) -> List<ChartSource>,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val now = timeUntil(resumesAt)
    val field = JewelTheme.textFieldStyle
    val fieldState = InputFieldState.of(enabled = true)
    val background = editorBackground()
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
        if (selected > SeriesMark.LIMIT) DefaultInformationBanner(Modifier.fillMaxWidth(), icon = null) {
            Text(
                strings.message("statistics.prices.limit", "shown" to SeriesMark.LIMIT, "all" to selected),
                Modifier.testTag("statistics.prices.limit"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val focus = Modifier.focusRequester(focusRequester)
            .focusable()
        Box(
            Modifier.weight(1f)
                .fillMaxWidth()
                .then(if (prices.isNullOrEmpty()) focus else Modifier), contentAlignment = Alignment.Center
        ) {
            if (prices.isNullOrEmpty()) {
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
                FlowRow(
                    Modifier.padding(bottom = 8.dp)
                        .testTag("statistics.legend"),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    prices.forEachIndexed { index, series ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val color = SeriesMark.color(index, JewelTheme.isDark)
                            Canvas(Modifier.size(10.dp)) {
                                SeriesMark.of(index)
                                    .drawInside(this, color, size.toRect())
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(series.target.name)
                            sellers[series.target.product.seller]?.let { seller ->
                                Spacer(Modifier.width(6.dp))
                                Text(seller, color = JewelTheme.globalColors.text.info)
                            }
                        }
                    }
                }
                val unit = prices.map { it.unit }
                    .distinct()
                    .singleOrNull()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (unit == null) strings.message("statistics.prices.title.mixed")
                        else strings.message("statistics.prices.title", "unit" to unit),
                        maxLines = 1
                    )
                    Spacer(Modifier.width(6.dp))
                    ChartHelp(strings.message("statistics.prices.help"), Modifier.testTag("statistics.prices.help"))
                }
                PriceChart(
                    prices,
                    until,
                    sources,
                    focus.weight(1f)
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
