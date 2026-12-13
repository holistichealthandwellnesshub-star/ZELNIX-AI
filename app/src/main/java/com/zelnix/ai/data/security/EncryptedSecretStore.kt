package com.zelnix.ai.data.security

import com.zelnix.ai.domain.repository.SecretStore
import java.util.Base64

/**
 * [SecretStore] that encrypts each value with a [SecretCipher] and keeps the Base64
 * ciphertext in a [KeyValueStorage]. Secret values are never logged.
 */
class EncryptedSecretStore(
    private val storage: KeyValueStorage,
    private val cipher: SecretCipher
) : SecretStore {

    override fun put(key: String, value: String): Boolean {
        if (value.isBlank()) return false
        return try {
            val encrypted = cipher.encrypt(value.toByteArray(Charsets.UTF_8))
            storage.putString(key, Base64.getEncoder().encodeToString(encrypted))
        } catch (e: Exception) {
            false
        }
    }

    override fun get(key: String): String? {
        val stored = storage.getString(key) ?: return null
        return try {
            val bytes = cipher.decrypt(Base64.getDecoder().decode(stored))
            String(bytes, Charsets.UTF_8)
        } catch (e: Exception) {
            // Corrupted data, or the Keystore key was lost (for example after a
            // restore or a lock-screen change). The caller treats this as "not configured".
            null
        }
    }

    // A stored ciphertext is not configured if it is corrupt or the Keystore key was lost.
    override fun has(key: String): Boolean = !get(key).isNullOrBlank()

    override fun delete(key: String) = storage.remove(key)
}
