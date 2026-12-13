package com.zelnix.ai.feature

/** Central, honest catalogue. A feature is not marked READY until its real integration exists. */
object FeatureCatalog {
    val all: List<FeatureCapability> = listOf(
        FeatureCapability("chat", "AI Chat", "Talk with configured AI providers.", FeatureGroup.ASSISTANT, FeatureAvailability.REQUIRES_SETUP),
        FeatureCapability("voice", "Voice Assistant", "Speech input, spoken responses and optional wake-word listening; requires Android permissions and device speech services.", FeatureGroup.ASSISTANT, FeatureAvailability.REQUIRES_SETUP),
        FeatureCapability("memory", "Personal Memory", "Review and manage saved assistant context.", FeatureGroup.ASSISTANT, FeatureAvailability.PLANNED),
        FeatureCapability("morning_brief", "Morning Brief", "A daily overview of your chosen information.", FeatureGroup.PRODUCTIVITY, FeatureAvailability.PLANNED),
        FeatureCapability("tasks", "Tasks & Reminders", "Organise tasks and reminder workflows.", FeatureGroup.PRODUCTIVITY, FeatureAvailability.PLANNED),
        FeatureCapability("documents", "Documents & PDF", "Create, read and summarise documents.", FeatureGroup.PRODUCTIVITY, FeatureAvailability.PLANNED),
        FeatureCapability("study", "Study Helper", "Explain topics and create revision material.", FeatureGroup.KNOWLEDGE, FeatureAvailability.PLANNED),
        FeatureCapability("coding", "Coding Assistant", "Explain code and help debug projects.", FeatureGroup.KNOWLEDGE, FeatureAvailability.PLANNED),
        FeatureCapability("youtube", "YouTube Studio", "Plan scripts, captions and video workflows.", FeatureGroup.CREATION, FeatureAvailability.PLANNED),
        FeatureCapability("image", "Image Studio", "Plan and generate visual content.", FeatureGroup.CREATION, FeatureAvailability.PLANNED),
        FeatureCapability("phone", "Phone Commands", "Device actions with explicit Android permissions.", FeatureGroup.DEVICE, FeatureAvailability.PLANNED),
        FeatureCapability("automation", "Personal Automation", "Build user-approved automation routines.", FeatureGroup.DEVICE, FeatureAvailability.PLANNED)
    )

    fun find(id: String): FeatureCapability? = all.firstOrNull { it.id == id }
}