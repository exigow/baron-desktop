package baron.infakt.keystore

import com.github.javakeyring.Keyring
import com.github.javakeyring.PasswordAccessException

object KeyringKeyStore : KeyStore {
    private const val SERVICE = "baron"
    private const val ACCOUNT = "api-key"

    override fun store(key: String) =
        Keyring.create()
            .use { it.setPassword(SERVICE, ACCOUNT, key) }

    override fun clear() {
        if (lookup() != null) Keyring.create()
            .use { it.deletePassword(SERVICE, ACCOUNT) }
    }

    override fun lookup(): String? =
        Keyring.create()
            .use {
                try {
                    it.getPassword(SERVICE, ACCOUNT)
                        ?.takeIf(String::isNotEmpty)
                } catch (_: PasswordAccessException) {
                    null
                }
            }
}
