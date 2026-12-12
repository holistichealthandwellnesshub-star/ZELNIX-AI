package com.zelnix.ai.domain.model.ai

/**
 * What the app knows about the selected provider. [hasKey] means a key is stored. It does not
 * mean the key works.
 */
data class AiStatus(
    val providerName: String,
    val model: String,
    val hasKey: Boolean
)
