package com.zelnix.ai.data.remote.elevenlabs

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ElevenLabsRequest(
    val text: String,
    @SerialName("model_id") val modelId: String
)
