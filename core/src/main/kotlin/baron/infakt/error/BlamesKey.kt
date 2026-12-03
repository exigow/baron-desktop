package baron.infakt.error

object BlamesKey {
    fun Throwable.blamesKey() =
        this is NoApiKeyError || this is InfaktApiError && rejectsKey
}
