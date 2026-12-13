package com.zelnix.ai.data.security

import android.content.Context

/** Minimal string storage, so the secret store can be tested without Android. */
interface KeyValueStorage {
    fun getString(key: String): String?
    fun putString(key: String, value: String): Boolean
    fun remove(key: String)
    fun contains(key: String): Boolean
}

/** [KeyValueStorage] backed by private SharedPreferences. Values are already encrypted. */
class SharedPreferencesStorage(
    context: Context,
    name: String = "zelnix_secure_store"
) : KeyValueStorage {

    private val prefs = context.applicationContext
        .getSharedPreferences(name, Context.MODE_PRIVATE)

    override fun getString(key: String): String? = prefs.getString(key, null)

    // commit() so the caller learns whether the write really happened.
    override fun putString(key: String, value: String): Boolean =
        prefs.edit().putString(key, value).commit()

    override fun remove(key: String) {
        prefs.edit().remove(key).commit()
    }

    override fun contains(key: String): Boolean = prefs.contains(key)
}
