package com.zelnix.ai.domain.model

/** The six groups (A to F) used in the master prompt's 44 feature systems. */
enum class FeatureGroup(val label: String) {
    CORE_INTELLIGENCE("Core interface & intelligence"),
    VOICE_COMMUNICATION("Voice & communication"),
    MEMORY_PERSONALIZATION("Memory & personalization"),
    PHONE_AUTOMATION("Phone & automation"),
    PRODUCTIVITY_CREATION("Productivity & creation"),
    SETTINGS_TOOLS("Settings & advanced tools")
}
