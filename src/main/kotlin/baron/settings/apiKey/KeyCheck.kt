package baron.settings.apiKey

sealed interface KeyCheck {
    data object Checking : KeyCheck
    data class Works(val key: String) : KeyCheck
    data class Fails(
        val key: String,
        val error: Throwable
    ) : KeyCheck
}
