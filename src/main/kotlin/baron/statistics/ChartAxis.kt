package baron.statistics

class ChartAxis(
    val labels: List<String>,
    val fractions: List<Float>,
    val baseline: Float?,
    val position: (Double) -> Float
)
