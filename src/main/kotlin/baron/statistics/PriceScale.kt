package baron.statistics

import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

class PriceScale(
    prices: List<Double>,
    intervals: Int
) {
    val step: Double
    val low: Double
    val ticks: List<Double>
    val labels: List<String>

    // important detail: the axis fits the prices instead of starting at zero, so small changes can be seen,
    // important detail: the labels have only the decimals the step needs, 14 and not 14.00,
    // important detail: below a whole unit it steps by 0.5, 0.1 or 0.05, never by 0.2, which reads as 14.80, 13.20,
    // important detail: and a price that never changed still gets an axis around it
    init {
        val min = prices.minOrNull() ?: 0.0
        val max = prices.maxOrNull() ?: 0.0
        val span = max(max(max - min, max * NARROWEST), MIN_STEP)
        val bottom = ((min + max - span) / 2).coerceAtLeast(0.0)
        val raw = span / intervals.coerceAtLeast(1)
        val magnitude = TEN.pow(floor(log10(raw)))
        step = (if (magnitude < 1.0) ROUND_STEPS else NICE_STEPS).map { it * magnitude }
            .first { it >= raw - ROUNDING }
            .coerceAtLeast(MIN_STEP)
        val first = floor(bottom / step + ROUNDING).toLong()
        val last = max(ceil((bottom + span) / step - ROUNDING).toLong(), first + 1)
        low = first * step
        ticks = (first..last).map { it * step }
        val decimals = DECIMALS.indexOfFirst { step >= it - ROUNDING }
        labels = ticks.map { "%.${decimals}f".format(Locale.ROOT, it) }
    }

    fun fraction(price: Double): Float =
        ((price - low) / (ticks.last() - low)).toFloat()

    companion object {
        const val MIN_STEP = 0.01
        private const val NARROWEST = 0.1
        private const val TEN = 10.0
        private const val ROUNDING = 1e-9
        private val DECIMALS = listOf(1.0, 0.1, 0.01)
        private val NICE_STEPS = listOf(1.0, 2.0, 5.0, 10.0)
        private val ROUND_STEPS = listOf(1.0, 5.0, 10.0)
    }
}
