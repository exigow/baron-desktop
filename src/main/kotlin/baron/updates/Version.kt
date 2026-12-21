package baron.updates

data class Version(
    val parts: List<Int>
) : Comparable<Version> {
    override fun compareTo(other: Version): Int {
        for (index in 0 until maxOf(parts.size, other.parts.size)) {
            val difference = (parts.getOrNull(index) ?: 0).compareTo(other.parts.getOrNull(index) ?: 0)
            if (difference != 0) return difference
        }
        return 0
    }

    override fun toString(): String =
        parts.joinToString(".")

    companion object {
        fun parse(text: String): Version? {
            val parts = text.trim()
                .removePrefix("v")
                .split(".")
                .map { it.toIntOrNull()?.takeIf { part -> part >= 0 } }
            return if (parts.any { it == null }) null else Version(parts.filterNotNull())
        }
    }
}
