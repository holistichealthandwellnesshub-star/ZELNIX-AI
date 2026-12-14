package com.zelnix.ai.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.zelnix.ai.data.local.ZelnixDatabase
import com.zelnix.ai.data.permission.AndroidPermissionChecker
import com.zelnix.ai.data.remote.NetworkFactory
import com.zelnix.ai.data.remote.elevenlabs.ElevenLabsClient
import com.zelnix.ai.data.remote.gemini.GeminiClient
import com.zelnix.ai.data.remote.openai.OpenAiClient
import com.zelnix.ai.data.repository.DataStoreActiveProfileStore
import com.zelnix.ai.data.repository.DataStoreAiSettingsRepository
import com.zelnix.ai.data.repository.DataStoreMemorySettingsRepository
import com.zelnix.ai.data.repository.DataStorePersonalizationRepository
import com.zelnix.ai.data.repository.DataStoreProfileKeyCleaner
import com.zelnix.ai.data.repository.DataStoreVoiceSettingsRepository
import com.zelnix.ai.data.repository.DataStoreWakeSettingsRepository
import com.zelnix.ai.data.repository.RoomChatRepository
import com.zelnix.ai.data.repository.RoomMemoryRepository
import com.zelnix.ai.data.repository.RoomProfileDataCleaner
import com.zelnix.ai.data.repository.StaticFeatureRepository
import com.zelnix.ai.data.security.EncryptedSecretStore
import com.zelnix.ai.data.security.SharedPreferencesStorage
import com.zelnix.ai.data.security.keystoreSecretCipher
import com.zelnix.ai.data.voice.AndroidAudioFocus
import com.zelnix.ai.data.voice.AndroidAudioPlayer
import com.zelnix.ai.data.voice.AndroidSpeechToText
import com.zelnix.ai.data.voice.AndroidTextToSpeech
import com.zelnix.ai.domain.ai.AiRouter
import com.zelnix.ai.domain.chat.ChatEngine
import com.zelnix.ai.domain.memory.MemoryManager
import com.zelnix.ai.domain.permission.PermissionChecker
import com.zelnix.ai.domain.personalization.PromptComposer
import com.zelnix.ai.domain.profile.CompositeProfileDataCleaner
import com.zelnix.ai.domain.profile.ProfileManager
import com.zelnix.ai.domain.repository.AiSettingsRepository
import com.zelnix.ai.domain.repository.ChatRepository
import com.zelnix.ai.domain.repository.FeatureRepository
import com.zelnix.ai.domain.repository.MemoryRepository
import com.zelnix.ai.domain.repository.MemorySettingsRepository
import com.zelnix.ai.domain.repository.PersonalizationRepository
import com.zelnix.ai.domain.repository.SecretStore
import com.zelnix.ai.domain.repository.VoiceSettingsRepository
import com.zelnix.ai.domain.repository.WakeSettingsRepository
import com.zelnix.ai.domain.voice.AudioFocusPort
import com.zelnix.ai.domain.voice.AudioPlayer
import com.zelnix.ai.domain.voice.CloudSpeechClient
import com.zelnix.ai.domain.voice.SpeechOutput
import com.zelnix.ai.domain.voice.SpeechToText
import com.zelnix.ai.domain.voice.TextToSpeechPort
import com.zelnix.ai.domain.voice.VoiceConversation
import com.zelnix.ai.domain.voice.WakeWordListener
import com.zelnix.ai.domain.voice.WakeWordRunner
import com.zelnix.ai.service.WakeWordServiceController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** Manual dependency container (composition root). */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val featureRepository: FeatureRepository by lazy { StaticFeatureRepository() }

    val secretStore: SecretStore by lazy {
        EncryptedSecretStore(SharedPreferencesStorage(appContext), keystoreSecretCipher())
    }

    private val database: ZelnixDatabase by lazy { ZelnixDatabase.build(appContext) }

    // Settings files that hold per-profile keys. Guest keys are deleted when a guest session starts or ends.
    private val memoryDataStore: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.create(
            produceFile = { appContext.preferencesDataStoreFile("memory_settings") }
        )
    }

    private val personalizationDataStore: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.create(
            produceFile = { appContext.preferencesDataStoreFile("personalization") }
        )
    }

    // Phase 4: profiles
    private val profileDataStore: DataStore<Preferences> by lazy {
        DataStoreActiveProfileStore.createDataStore(CoroutineScope(Dispatchers.IO + SupervisorJob())) {
            appContext.preferencesDataStoreFile("profile")
        }
    }

    val profileManager: ProfileManager by lazy {
        ProfileManager(
            store = DataStoreActiveProfileStore(profileDataStore),
            cleaner = CompositeProfileDataCleaner(
                listOf(
                    RoomProfileDataCleaner(database),
                    DataStoreProfileKeyCleaner(listOf(memoryDataStore, personalizationDataStore))
                )
            ),
            scope = appScope
        )
    }

    val chatRepository: ChatRepository by lazy {
        RoomChatRepository(database.chatDao(), profileManager)
    }

    // Phase 4: memory
    val memorySettingsRepository: MemorySettingsRepository by lazy {
        DataStoreMemorySettingsRepository(memoryDataStore, profileManager)
    }

    val memoryRepository: MemoryRepository by lazy {
        RoomMemoryRepository(database.memoryDao(), database.chatDao(), profileManager)
    }

    val memoryManager: MemoryManager by lazy {
        MemoryManager(memoryRepository, memorySettingsRepository)
    }

    // Phase 4: personalization
    val personalizationRepository: PersonalizationRepository by lazy {
        DataStorePersonalizationRepository(personalizationDataStore, profileManager)
    }

    val promptComposer: PromptComposer by lazy {
        PromptComposer(personalizationRepository, memoryManager)
    }

    private val settingsDataStore: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.create(
            produceFile = { appContext.preferencesDataStoreFile("ai_settings") }
        )
    }

    val aiSettingsRepository: AiSettingsRepository by lazy {
        DataStoreAiSettingsRepository(settingsDataStore)
    }

    private val okHttpClient by lazy { NetworkFactory.defaultOkHttpClient() }

    val aiRouter: AiRouter by lazy {
        AiRouter(
            clients = listOf(
                OpenAiClient(okHttpClient = okHttpClient),
                GeminiClient(okHttpClient = okHttpClient)
            ),
            secrets = secretStore,
            settingsRepository = aiSettingsRepository
        )
    }

    val chatEngine: ChatEngine by lazy {
        ChatEngine(chats = chatRepository, router = aiRouter, addons = promptComposer)
    }

    // Phase 3: voice
    val permissionChecker: PermissionChecker by lazy { AndroidPermissionChecker(appContext) }

    val speechToText: SpeechToText by lazy { AndroidSpeechToText(appContext) }

    val textToSpeech: TextToSpeechPort by lazy { AndroidTextToSpeech(appContext) }

    private val voiceDataStore: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.create(
            produceFile = { appContext.preferencesDataStoreFile("voice_settings") }
        )
    }

    val voiceSettingsRepository: VoiceSettingsRepository by lazy {
        DataStoreVoiceSettingsRepository(voiceDataStore)
    }

    val cloudSpeech: CloudSpeechClient by lazy { ElevenLabsClient(okHttpClient = okHttpClient) }

    val audioPlayer: AudioPlayer by lazy { AndroidAudioPlayer() }

    val audioFocus: AudioFocusPort by lazy { AndroidAudioFocus(appContext) }

    val speechOutput: SpeechOutput by lazy {
        SpeechOutput(
            settings = voiceSettingsRepository,
            secrets = secretStore,
            cloud = cloudSpeech,
            player = audioPlayer,
            tts = textToSpeech,
            focus = audioFocus
        )
    }

    private val wakeDataStore: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.create(
            produceFile = { appContext.preferencesDataStoreFile("wake_settings") }
        )
    }

    val wakeSettingsRepository: WakeSettingsRepository by lazy {
        DataStoreWakeSettingsRepository(wakeDataStore)
    }

    val voiceConversation: VoiceConversation by lazy {
        VoiceConversation(
            stt = speechToText,
            output = speechOutput,
            engine = chatEngine,
            settings = voiceSettingsRepository,
            permissions = permissionChecker
        )
    }

    val wakeWordListener: WakeWordListener by lazy {
        WakeWordListener(
            stt = speechToText,
            voiceSettings = voiceSettingsRepository,
            wakeSettings = wakeSettingsRepository,
            permissions = permissionChecker
        )
    }

    val wakeWordRunner: WakeWordRunner by lazy {
        WakeWordRunner(listener = wakeWordListener, conversation = voiceConversation)
    }

    /**
     * Called once from Application.onCreate. Loading the profile here also deletes leftover guest
     * data after a restart. Whenever the profile changes, background listening is stopped and the
     * voice conversation forgets its chat, so nothing carries over between profiles.
     */
    fun start() {
        appScope.launch {
            profileManager.current.filterNotNull().collect {
                WakeWordServiceController.stop(appContext)
                voiceConversation.useChat(null)
            }
        }
    }
}
