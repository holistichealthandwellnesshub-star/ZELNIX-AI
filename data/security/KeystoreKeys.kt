package com.zelnix.ai.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Creates and loads the non-exportable AES key held by the Android Keystore. */
object KeystoreKeys {

    private const val PROVIDER = "AndroidKeyStore"
    private const val SECRETS_ALIAS = "zelnix_secrets_key_v1"

    @Synchronized
    fun getOrCreate(alias: String = SECRETS_ALIAS): SecretKey {
        val keyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}

/** The cipher the app uses for secrets: AES-GCM with a Keystore-backed key. */
fun keystoreSecretCipher(): SecretCipher = AesGcmCipher { KeystoreKeys.getOrCreate() }
