package com.zelnix.ai.domain.repository

/**
 * Storage for secrets such as API keys. Calls are synchronous and touch disk and the
 * Android Keystore, so call them from a background dispatcher.
 */
interface SecretStore {
    /** Stores [value] under [key]. Returns false if it could not be stored securely. */
    fun put(key: String, value: String): Boolean

    /** Returns the secret, or null if it is missing or can no longer be decrypted. */
    fun get(key: String): String?

    fun has(key: String): Boolean

    fun delete(key: String)
}
