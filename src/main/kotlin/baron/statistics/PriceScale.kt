package baron.statistics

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

    // important detail: the axis fits the prices instead of starting at zero, so small changes can be seen,
    // important detail: and a price that never changed still gets an axis around it
    init {
        val min = prices.minOrNull() ?: 0.0
        val max = prices.maxOrNull() ?: 0.0
        val span = max(max(max - min, max * NARROWEST), MIN_STEP)
        val bottom = ((min + max - span) / 2).coerceAtLeast(0.0)
        val raw = span / intervals.coerceAtLeast(1)
        val magnitude = TEN.pow(floor(log10(raw)))
        step = NICE_STEPS.map { it * magnitude }
            .first { it >= raw - ROUNDING }
            .coerceAtLeast(MIN_STEP)
        val first = floor(bottom / step + ROUNDING).toLong()
        val last = max(ceil((bottom + span) / step - ROUNDING).toLong(), first + 1)
        low = first * step
        ticks = (first..last).map { it * step }
    }

    fun fraction(price: Double): Float =
        ((price - low) / (ticks.last() - low)).toFloat()

    companion object {
        const val MIN_STEP = 0.01
        private const val NARROWEST = 0.1
        private const val TEN = 10.0
        private const val ROUNDING = 1e-9
        private val NICE_STEPS = listOf(1.0, 2.0, 5.0, 10.0)
    }
}
