package com.zelnix.ai.integration

enum class IntegrationStatus { NOT_CONFIGURED, CONNECTED, NEEDS_ATTENTION, DISABLED }

data class IntegrationProvider(
    val id: String,
    val name: String,
    val purpose: String,
    val status: IntegrationStatus = IntegrationStatus.NOT_CONFIGURED
)

/** These are honest setup placeholders; no account is assumed to be connected. */
object IntegrationCatalog {
    val providers = listOf(
        IntegrationProvider("openai", "OpenAI", "AI chat provider"),
        IntegrationProvider("gemini", "Google Gemini", "AI chat provider"),
        IntegrationProvider("speech", "Android Speech", "Voice input"),
        IntegrationProvider("tts", "Android Text-to-Speech", "Spoken responses"),
        IntegrationProvider("youtube", "YouTube", "Video publishing workflows")
    )
}