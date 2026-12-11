package com.zelnix.ai.ui.aisettings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zelnix.ai.core.MessageKind
import com.zelnix.ai.core.UiMessage
import com.zelnix.ai.data.remote.ApiKeyFormat
import com.zelnix.ai.domain.ai.AiRouter
import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.ai.AiProviderId
import com.zelnix.ai.domain.model.ai.AiResult
import com.zelnix.ai.domain.model.ai.AiSettings
import com.zelnix.ai.domain.repository.AiSettingsRepository
import com.zelnix.ai.domain.repository.SecretStore
import com.zelnix.ai.zelnixApplication
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * UI state of one provider card. [modelInput] is null while the user has not edited the model
 * field, so the field then shows [savedModel].
 */
data class ProviderUiState(
    val provider: AiProviderId,
    val savedModel: String,
    val hasKey: Boolean = false,
    val modelInput: String? = null,
    val keyInput: String = "",
    val models: List<String> = emptyList(),
    val working: Boolean = false,
    val message: UiMessage? = null
) {
    val modelText: String get() = modelInput ?: savedModel

    /** True when the field holds text that has not been saved yet. */
    val modelDirty: Boolean get() = modelInput != null && modelInput.trim() != savedModel
}

data class AiSettingsUiState(
    val selected: AiProviderId = AiProviderId.OPENAI,
    val fallbackEnabled: Boolean = false,
    val providers: List<ProviderUiState> = emptyList(),
    val generalMessage: UiMessage? = null
)

class AiSettingsViewModel(
    private val router: AiRouter,
    private val settings: AiSettingsRepository,
    private val secrets: SecretStore,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _state = MutableStateFlow(
        AiSettingsUiState(
            providers = AiProviderId.entries.map {
                ProviderUiState(provider = it, savedModel = it.suggestedModel)
            }
        )
    )
    val uiState: StateFlow<AiSettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settings.settings.collect { s -> _state.update { it.withSettings(s) } }
        }
        refreshKeys()
    }

    fun setKeyInput(provider: AiProviderId, text: String) =
        updateProvider(provider) { it.copy(keyInput = text) }

    fun setModelInput(provider: AiProviderId, text: String) =
        updateProvider(provider) { it.copy(modelInput = text) }

    fun saveKey(provider: AiProviderId) {
        val current = providerState(provider)
        if (current.working) return
        val key = current.keyInput.trim()
        if (key.isEmpty()) {
            say(provider, "Paste an API key first.", MessageKind.WARNING)
            return
        }
        if (!ApiKeyFormat.isPlausible(key)) {
            say(
                provider,
                "The key contains characters that are not allowed, such as spaces, line breaks " +
                    "or non-English letters. Check what you pasted.",
                MessageKind.ERROR
            )
            return
        }
        updateProvider(provider) { it.copy(working = true, message = null) }
        viewModelScope.launch {
            val stored = withContext(io) { secrets.put(provider.secretKey, key) }
            updateProvider(provider) {
                if (stored) {
                    it.copy(
                        working = false,
                        hasKey = true,
                        keyInput = "",
                        models = emptyList(),
                        message = UiMessage(
                            "Key saved on this device. It has not been tested yet.",
                            MessageKind.SUCCESS
                        )
                    )
                } else {
                    it.copy(
                        working = false,
                        message = UiMessage(
                            "Could not store the key securely on this device.",
                            MessageKind.ERROR
                        )
                    )
                }
            }
        }
    }

    fun deleteKey(provider: AiProviderId) {
        if (providerState(provider).working) return
        updateProvider(provider) { it.copy(working = true, message = null) }
        viewModelScope.launch {
            withContext(io) { secrets.delete(provider.secretKey) }
            updateProvider(provider) {
                it.copy(
                    working = false,
                    hasKey = false,
                    keyInput = "",
                    models = emptyList(),
                    message = UiMessage("Key deleted from this device.", MessageKind.INFO)
                )
            }
        }
    }

    fun saveModel(provider: AiProviderId) {
        val current = providerState(provider)
        if (current.working || current.modelInput == null) return
        viewModelScope.launch {
            when (val result = settings.setModel(provider, current.modelInput)) {
                is DataResult.Ok -> updateProvider(provider) {
                    it.copy(
                        modelInput = null,
                        message = UiMessage("Model saved. Use Test model to check it works.", MessageKind.SUCCESS)
                    )
                }
                is DataResult.Failed -> say(provider, result.message, MessageKind.ERROR)
            }
        }
    }

    /** Clears the custom model so the suggested one is used again. */
    fun resetModel(provider: AiProviderId) {
        viewModelScope.launch {
            when (val result = settings.setModel(provider, "")) {
                is DataResult.Ok -> updateProvider(provider) {
                    it.copy(modelInput = null, message = UiMessage("Model reset to the suggested one.", MessageKind.INFO))
                }
                is DataResult.Failed -> say(provider, result.message, MessageKind.ERROR)
            }
        }
    }

    /** Loads the models this key can use. Proves the key works, not that a model name does. */
    fun checkKey(provider: AiProviderId) {
        val current = providerState(provider)
        if (current.working) return
        if (!current.hasKey) {
            say(provider, "Save an API key first.", MessageKind.WARNING)
            return
        }
        updateProvider(provider) { it.copy(working = true, message = null) }
        viewModelScope.launch {
            val result = router.listModels(provider)
            updateProvider(provider) {
                when (result) {
                    is AiResult.Success -> it.copy(
                        working = false,
                        models = result.value,
                        message = UiMessage(
                            "The key was accepted and ${result.value.size} models are available. " +
                                "This proves the key works, not that your chosen model name does. " +
                                "Use Test model for that.",
                            MessageKind.SUCCESS
                        )
                    )
                    is AiResult.Failure -> it.copy(
                        working = false,
                        message = UiMessage(result.error.userMessage, MessageKind.ERROR)
                    )
                }
            }
        }
    }

    /** Sends one tiny real request with the saved model. Uses a few tokens of the user's quota. */
    fun testModel(provider: AiProviderId) {
        val current = providerState(provider)
        if (current.working) return
        if (current.modelDirty) {
            say(provider, "Save the model name first. The test uses the saved name.", MessageKind.WARNING)
            return
        }
        if (!current.hasKey) {
            say(provider, "Save an API key first.", MessageKind.WARNING)
            return
        }
        updateProvider(provider) { it.copy(working = true, message = null) }
        viewModelScope.launch {
            val result = router.testModel(provider)
            updateProvider(provider) {
                when (result) {
                    is AiResult.Success -> it.copy(
                        working = false,
                        message = UiMessage(
                            "Model ${result.value.model} answered: ${result.value.text.trim().take(80)}",
                            MessageKind.SUCCESS
                        )
                    )
                    is AiResult.Failure -> it.copy(
                        working = false,
                        message = UiMessage(result.error.userMessage, MessageKind.ERROR)
                    )
                }
            }
        }
    }

    fun selectProvider(provider: AiProviderId) {
        viewModelScope.launch { reportGeneral(settings.setSelectedProvider(provider)) }
    }

    fun setFallbackEnabled(enabled: Boolean) {
        viewModelScope.launch { reportGeneral(settings.setFallbackEnabled(enabled)) }
    }

    private fun reportGeneral(result: DataResult<Unit>) {
        _state.update {
            it.copy(
                generalMessage = (result as? DataResult.Failed)
                    ?.let { failed -> UiMessage(failed.message, MessageKind.ERROR) }
            )
        }
    }

    private fun refreshKeys() {
        viewModelScope.launch {
            val configured = router.configuredProviders()
            _state.update { s ->
                s.copy(providers = s.providers.map { it.copy(hasKey = it.provider in configured) })
            }
        }
    }

    private fun providerState(provider: AiProviderId): ProviderUiState =
        _state.value.providers.first { it.provider == provider }

    private fun updateProvider(provider: AiProviderId, change: (ProviderUiState) -> ProviderUiState) {
        _state.update { s ->
            s.copy(providers = s.providers.map { if (it.provider == provider) change(it) else it })
        }
    }

    private fun say(provider: AiProviderId, text: String, kind: MessageKind) =
        updateProvider(provider) { it.copy(message = UiMessage(text, kind)) }

    private fun AiSettingsUiState.withSettings(s: AiSettings) = copy(
        selected = s.selectedProvider,
        fallbackEnabled = s.fallbackEnabled,
        providers = providers.map { it.copy(savedModel = s.modelFor(it.provider)) }
    )

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val c = zelnixApplication().container
                AiSettingsViewModel(c.aiRouter, c.aiSettingsRepository, c.secretStore)
            }
        }
    }
}
