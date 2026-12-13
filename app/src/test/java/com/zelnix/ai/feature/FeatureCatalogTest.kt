package com.zelnix.ai.feature

import com.zelnix.ai.diagnostics.DiagnosticReportFactory
import com.zelnix.ai.integration.IntegrationCatalog
import com.zelnix.ai.integration.IntegrationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureCatalogTest {
    @Test fun featureIdsAreUniqueAndNonBlank() {
        val ids = FeatureCatalog.all.map { it.id }
        assertTrue(ids.isNotEmpty())
        assertTrue(ids.all { it.isNotBlank() })
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test fun everyFeatureHasReadableContent() {
        assertTrue(FeatureCatalog.all.all {
            it.title.isNotBlank() && it.description.isNotBlank()
        })
    }

    @Test fun integrationsDoNotPretendToBeConnected() {
        assertFalse(IntegrationCatalog.providers.any {
            it.status == IntegrationStatus.CONNECTED
        })
    }

    @Test fun localDiagnosticsPass() {
        val report = DiagnosticReportFactory.create()
        assertEquals(report.totalCount, report.passedCount)
    }
    @Test fun implementedVoiceAssistantIsNotMarkedAsPlanned() {
        val voice = FeatureCatalog.all.single { it.id == "voice" }
        assertEquals(FeatureAvailability.REQUIRES_SETUP, voice.availability)
        assertTrue(voice.description.contains("Speech input"))
    }

}