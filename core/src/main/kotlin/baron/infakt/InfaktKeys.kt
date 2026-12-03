package baron.infakt

import baron.infakt.error.NoApiKeyError
import baron.infakt.keystore.KeyStore
import baron.infakt.keystore.MemoryKeyStore
import baron.infakt.keystore.SystemKeyStore

object InfaktKeys {
    var keyStore: KeyStore = System.getenv("BARON_API_KEY")
        ?.let(::MemoryKeyStore) ?: SystemKeyStore

    @Volatile
    private var apiKey: String? = null

    fun storeApiKey(key: String) {
        keyStore.store(key)
        apiKey = key
    }

    fun clearApiKey() {
        keyStore.clear()
        apiKey = null
    }

    fun apiKey(): String =
        apiKey ?: keyStore.lookup()
            ?.also { apiKey = it } ?: throw NoApiKeyError()

    fun apiKeyLoaded() =
        apiKey != null

    fun loadedApiKey() =
        apiKey
}
