package com.zelnix.ai.domain.model

import com.zelnix.ai.core.FeatureStatus

/**
 * One of the 44 main feature systems.
 *
 * @property id Feature number from the master prompt (1 to 44).
 * @property phase Roadmap phase (1 to 12) in which the feature is built.
 * @property status Honest implementation status as of the current phase.
 * @property note What works and what does not. Required for every feature that is not PLANNED.
 */
data class FeatureDefinition(
    val id: Int,
    val title: String,
    val summary: String,
    val group: FeatureGroup,
    val phase: Int,
    val status: FeatureStatus,
    val note: String? = null
)
