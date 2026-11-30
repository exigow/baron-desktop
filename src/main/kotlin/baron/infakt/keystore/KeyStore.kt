package baron.infakt.keystore

interface KeyStore {
    fun store(key: String)
    fun clear()
    fun lookup(): String?
}
