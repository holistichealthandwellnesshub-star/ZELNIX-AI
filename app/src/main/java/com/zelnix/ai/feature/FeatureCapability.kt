package com.zelnix.ai.feature

enum class FeatureGroup(val title: String) {
    ASSISTANT("Assistant"), PRODUCTIVITY("Productivity"), CREATION("Creation"),
    KNOWLEDGE("Knowledge"), DEVICE("Device")
}

enum class FeatureAvailability { READY, REQUIRES_SETUP, PLANNED }

data class FeatureCapability(
    val id: String,
    val title: String,
    val description: String,
    val group: FeatureGroup,
    val availability: FeatureAvailability
)