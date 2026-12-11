package com.zelnix.ai.diagnostics

import com.zelnix.ai.feature.FeatureCatalog
import com.zelnix.ai.integration.IntegrationCatalog
import com.zelnix.ai.integration.IntegrationStatus

data class DiagnosticItem(val name: String, val passed: Boolean, val detail: String)

data class DiagnosticReport(val items: List<DiagnosticItem>) {
    val passedCount: Int get() = items.count { it.passed }
    val totalCount: Int get() = items.size
}

/** Local, non-invasive checks only. This does not claim that a network/provider call succeeded. */
object DiagnosticReportFactory {
    fun create(): DiagnosticReport {
        val ids = FeatureCatalog.all.map { it.id }
        val providersHaveIds = IntegrationCatalog.providers.all { it.id.isNotBlank() }
        val noProviderPretendsConnected = IntegrationCatalog.providers.none {
            it.status == IntegrationStatus.CONNECTED
        }
        return DiagnosticReport(
            listOf(
                DiagnosticItem("Feature catalogue", FeatureCatalog.all.isNotEmpty(),
                    "${FeatureCatalog.all.size} feature entries registered."),
                DiagnosticItem("Unique feature IDs", ids.size == ids.distinct().size,
                    "Feature identifiers must be unique."),
                DiagnosticItem("Integration definitions", providersHaveIds,
                    "Every provider has an identifier."),
                DiagnosticItem("Connection state honesty", noProviderPretendsConnected,
                    "Providers remain unconnected until a real connection flow is implemented.")
            )
        )
    }
}