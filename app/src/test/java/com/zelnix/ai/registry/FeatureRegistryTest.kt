package com.zelnix.ai.registry

import com.zelnix.ai.core.FeatureStatus
import com.zelnix.ai.domain.model.FeatureGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureRegistryTest {

    @Test
    fun registryHasExactly44Features() {
        assertEquals(44, FeatureRegistry.all.size)
    }

    @Test
    fun idsAreContiguousFrom1To44() {
        assertEquals((1..44).toList(), FeatureRegistry.all.map { it.id })
    }

    @Test
    fun groupSizesMatchMasterPrompt() {
        val sizes = FeatureRegistry.byGroup().mapValues { it.value.size }
        assertEquals(8, sizes[FeatureGroup.CORE_INTELLIGENCE])
        assertEquals(6, sizes[FeatureGroup.VOICE_COMMUNICATION])
        assertEquals(3, sizes[FeatureGroup.MEMORY_PERSONALIZATION])
        assertEquals(8, sizes[FeatureGroup.PHONE_AUTOMATION])
        assertEquals(10, sizes[FeatureGroup.PRODUCTIVITY_CREATION])
        assertEquals(9, sizes[FeatureGroup.SETTINGS_TOOLS])
    }

    @Test
    fun titlesAndSummariesAreNotBlankAndTitlesAreUnique() {
        assertTrue(FeatureRegistry.all.all { it.title.isNotBlank() && it.summary.isNotBlank() })
        assertEquals(44, FeatureRegistry.all.map { it.title }.toSet().size)
    }

    @Test
    fun phasesAreWithinRoadmapRange() {
        assertTrue(FeatureRegistry.all.all { it.phase in 1..12 })
    }

    @Test
    fun onlyThreeFeaturesArePartialAndNoneAreImplementedInPhase1() {
        val partial = FeatureRegistry.all.filter { it.status == FeatureStatus.PARTIAL }.map { it.id }
        assertEquals(listOf(1, 2, 39), partial)
        assertTrue(FeatureRegistry.all.none { it.status == FeatureStatus.IMPLEMENTED })
    }

    @Test
    fun findReturnsFeatureOrNull() {
        assertNotNull(FeatureRegistry.find(1))
        assertNotNull(FeatureRegistry.find(44))
        assertNull(FeatureRegistry.find(0))
        assertNull(FeatureRegistry.find(45))
    }

    @Test
    fun noLegacyBrandingInRegistry() {
        val legacy = Regex("\\b(yasmin|sara)\\b", RegexOption.IGNORE_CASE)
        assertTrue(FeatureRegistry.all.none {
            legacy.containsMatchIn(it.title) || legacy.containsMatchIn(it.summary)
        })
    }
}
