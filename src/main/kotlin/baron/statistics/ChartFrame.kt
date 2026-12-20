package baron.statistics

class ChartFrame(
    val origin: Float,
    val slot: Float,
    val top: Float,
    val bottom: Float,
    val visible: IntRange,
    private val axis: ChartAxis
) {
    fun x(month: Int, part: Float = HALF): Float =
        origin + slot * (month + part)

    fun y(fraction: Float): Float =
        bottom - fraction * (bottom - top)

    fun y(value: Double): Float =
        y(axis.position(value))

    companion object {
        private const val HALF = 0.5f
    }
}
