package baron.infakt.keystore

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import baron.util.PathManager
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes

// important detail: kept in a file of the application, encrypted with a key that never leaves the Android Keystore.
object SystemKeyStore : KeyStore {
    private const val PROVIDER = "AndroidKeyStore"
    private const val ALIAS = "baron-api-key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    override fun store(key: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        PathManager.keyFile.writeBytes(cipher.iv + cipher.doFinal(key.toByteArray()))
    }

    override fun clear() {
        PathManager.keyFile.deleteIfExists()
    }

    override fun lookup(): String? =
        runCatching {
            val bytes = PathManager.keyFile.takeIf { it.exists() }
                ?.readBytes() ?: return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
            String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES)).takeIf { it.isNotEmpty() }
        }.getOrNull()

    private fun secretKey(): SecretKey {
        val keys = java.security.KeyStore.getInstance(PROVIDER)
            .apply { load(null) }
        (keys.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val spec = KeyGenParameterSpec.Builder(ALIAS, purposes)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
            .apply { init(spec) }
            .generateKey()
    }
}
