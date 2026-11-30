package baron.sync.error

class RejectedRowError(
    val name: String,
    val reasons: List<String>,
    cause: Throwable
) : Exception("rejected row", cause)
