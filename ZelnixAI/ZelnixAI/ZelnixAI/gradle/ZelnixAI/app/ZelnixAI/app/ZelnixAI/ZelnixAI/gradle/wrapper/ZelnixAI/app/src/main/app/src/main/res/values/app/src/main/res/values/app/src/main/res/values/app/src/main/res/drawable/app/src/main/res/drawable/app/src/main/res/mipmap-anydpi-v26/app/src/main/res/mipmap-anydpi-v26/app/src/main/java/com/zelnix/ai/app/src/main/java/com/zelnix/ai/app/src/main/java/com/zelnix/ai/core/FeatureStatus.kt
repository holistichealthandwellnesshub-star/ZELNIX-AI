package com.zelnix.ai.core

/**
 * Implementation status for every feature, as required by the master prompt.
 * Used by the feature registry and shown in the UI by the status chip.
 */
enum class FeatureStatus(val label: String) {
    IMPLEMENTED("Implemented"),
    PARTIAL("Partial"),
    REQUIRES_CONFIGURATION("Requires configuration"),
    REQUIRES_PERMISSION("Requires permission"),
    EXTERNAL_DEPENDENCY("External dependency"),
    PLANNED("Planned")
}
