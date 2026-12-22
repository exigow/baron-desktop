package baron.statistics

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

class ChartMark(
    val area: Rect,
    val text: String,
    val color: Color,
    val place: Any,
    val level: Float,
    val shape: SeriesMark? = null,
    val sources: () -> List<ChartSource>
) {
    companion object {
        private const val MONEY_SCALE = 2

        fun of(
            area: Rect,
            value: BigDecimal,
            color: Color,
            place: Any,
            level: Float = area.center.y,
            shape: SeriesMark? = null,
            sources: () -> List<ChartSource>
        ): ChartMark =
            ChartMark(area, text(value), color, place, level, shape, sources)

        private fun text(value: BigDecimal): String {
            val rounded = value.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
            val whole = rounded.setScale(0, RoundingMode.DOWN)
            val sign = if (rounded.signum() < 0 && whole.signum() == 0) "-" else ""
            val cents = rounded.subtract(whole)
                .abs()
                .movePointRight(MONEY_SCALE)
                .toInt()
            return sign + "%,d.%02d".format(Locale.ROOT, whole.toBigInteger(), cents).replace(',', ' ')
        }
    }
}
