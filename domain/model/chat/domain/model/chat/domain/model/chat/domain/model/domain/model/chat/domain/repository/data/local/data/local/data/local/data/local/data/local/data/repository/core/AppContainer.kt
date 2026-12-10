package com.zelnix.ai.core

import android.content.Context
import com.zelnix.ai.data.local.ZelnixDatabase
import com.zelnix.ai.data.repository.RoomChatRepository
import com.zelnix.ai.data.repository.StaticFeatureRepository
import com.zelnix.ai.data.security.EncryptedSecretStore
import com.zelnix.ai.data.security.SharedPreferencesStorage
import com.zelnix.ai.data.security.keystoreSecretCipher
import com.zelnix.ai.domain.repository.ChatRepository
import com.zelnix.ai.domain.repository.FeatureRepository
import com.zelnix.ai.domain.repository.SecretStore

/** Manual dependency container (composition root). Later batches add more dependencies here. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val featureRepository: FeatureRepository by lazy { StaticFeatureRepository() }

    val secretStore: SecretStore by lazy {
        EncryptedSecretStore(SharedPreferencesStorage(appContext), keystoreSecretCipher())
    }

    private val database: ZelnixDatabase by lazy { ZelnixDatabase.build(appContext) }

    val chatRepository: ChatRepository by lazy { RoomChatRepository(database.chatDao()) }
}
