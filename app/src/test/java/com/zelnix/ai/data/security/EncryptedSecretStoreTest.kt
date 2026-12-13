package com.zelnix.ai.data.security

import java.util.Base64
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryStorage : KeyValueStorage {
    val map = mutableMapOf<String, String>()
    override fun getString(key: String): String? = map[key]
    override fun putString(key: String, value: String): Boolean {
        map[key] = value
        return true
    }
    override fun remove(key: String) {
        map.remove(key)
    }
    override fun contains(key: String): Boolean = map.containsKey(key)
}

/**
 * These tests use a software AES key. They verify the storage format and error handling.
 * The Android Keystore itself cannot run on the JVM and is only verified on a device.
 */
class EncryptedSecretStoreTest {

    private fun newKey(): SecretKey =
        KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    private fun storeWith(storage: KeyValueStorage, key: SecretKey = newKey()) =
        EncryptedSecretStore(storage, AesGcmCipher { key })

    @Test
    fun roundTripReturnsTheSameValue() {
        val store = storeWith(InMemoryStorage())
        assertTrue(store.put("k", "sk-test-123"))
        assertEquals("sk-test-123", store.get("k"))
    }

    @Test
    fun storedValueIsNotPlaintext() {
        val storage = InMemoryStorage()
        storeWith(storage).put("k", "sk-test-123")
        val raw = storage.map.getValue("k")
        assertFalse(raw.contains("sk-test-123"))
    }

    @Test
    fun samePlaintextEncryptsDifferentlyEachTime() {
        val storage = InMemoryStorage()
        val store = storeWith(storage)
        store.put("a", "same-secret")
        store.put("b", "same-secret")
        assertNotEquals(storage.map.getValue("a"), storage.map.getValue("b"))
    }

    @Test
    fun overwriteReplacesTheOldValue() {
        val store = storeWith(InMemoryStorage())
        store.put("k", "old")
        store.put("k", "new")
        assertEquals("new", store.get("k"))
    }

    @Test
    fun deleteRemovesTheSecret() {
        val store = storeWith(InMemoryStorage())
        store.put("k", "value")
        assertTrue(store.has("k"))
        store.delete("k")
        assertFalse(store.has("k"))
        assertNull(store.get("k"))
    }

    @Test
    fun blankValuesAreRejected() {
        val store = storeWith(InMemoryStorage())
        assertFalse(store.put("k", ""))
        assertFalse(store.put("k", "   "))
        assertFalse(store.has("k"))
    }

    @Test
    fun missingKeyReturnsNull() {
        assertNull(storeWith(InMemoryStorage()).get("nothing"))
    }

    @Test
    fun tamperedCiphertextReturnsNull() {
        val storage = InMemoryStorage()
        val store = storeWith(storage)
        store.put("k", "value")
        val bytes = Base64.getDecoder().decode(storage.map.getValue("k"))
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 0x01).toByte()
        storage.map["k"] = Base64.getEncoder().encodeToString(bytes)
        assertNull(store.get("k"))
        assertFalse(store.has("k"))
    }

    @Test
    fun wrongKeyReturnsNullInsteadOfCrashing() {
        val storage = InMemoryStorage()
        storeWith(storage).put("k", "value")
        val otherKeyStore = storeWith(storage)
        assertNull(otherKeyStore.get("k"))
        assertFalse(otherKeyStore.has("k"))
        assertNotNull(storage.map["k"])
    }

    @Test
    fun garbageInStorageReturnsNull() {
        val storage = InMemoryStorage()
        storage.map["k"] = "not base64 !!!"
        val store = storeWith(storage)
        assertNull(store.get("k"))
        assertFalse(store.has("k"))
    }
}
