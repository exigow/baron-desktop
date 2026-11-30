package baron.infakt.keystore

class MemoryKeyStore(
    @Volatile var key: String? = null,
) : KeyStore {
    override fun store(key: String) {
        this.key = key
    }

    override fun clear() {
        key = null
    }

    override fun lookup() =
        key
}
