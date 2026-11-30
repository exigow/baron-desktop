package baron.statistics

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

class IncomeScale(
    values: List<Long>,
    intervals: Int
) {
    val step: Long
    val low: Long
    val high: Long
    val ticks: List<Long>

    init {
        val min = minOf(values.minOrNull() ?: 0, 0)
        val max = maxOf(values.maxOrNull() ?: 0, 0)
        val raw = (max - min).coerceAtLeast(MIN_STEP).toDouble() / intervals.coerceAtLeast(1)
        val magnitude = TEN.pow(floor(log10(raw)))
        step = NICE_STEPS.map { (it * magnitude).toLong() }
            .first { it >= raw }
            .coerceAtLeast(MIN_STEP)
        low = Math.floorDiv(min, step) * step
        high = maxOf(-Math.floorDiv(-max, step) * step, low + step)
        ticks = (low..high step step).toList()
    }

    fun fraction(value: Long): Float =
        (value - low).toFloat() / (high - low)

    companion object {
        const val MIN_STEP = 100L
        private const val TEN = 10.0
        private const val MIN_INTERVALS = 2
        private const val MAX_INTERVALS = 12
        private val NICE_STEPS = listOf(1, 2, 5, 10)
        private val LABEL_STEPS = listOf(1, 2, 3, 6)

        fun intervals(height: Float, spacing: Float): Int =
            (height / spacing).toInt()
                .coerceIn(MIN_INTERVALS, MAX_INTERVALS)

        fun monthLabelStep(slot: Float, label: Float): Int? =
            LABEL_STEPS.firstOrNull { slot * it >= label }
    }
}
