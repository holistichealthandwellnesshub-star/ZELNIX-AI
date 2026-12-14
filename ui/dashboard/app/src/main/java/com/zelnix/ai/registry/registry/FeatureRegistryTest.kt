package com.zelnix.ai.registry

import com.zelnix.ai.core.FeatureStatus
import com.zelnix.ai.domain.model.FeatureGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureRegistryTest {

    private fun idsWith(status: FeatureStatus) =
        FeatureRegistry.all.filter { it.status == status }.map { it.id }

    private fun note(id: Int) = FeatureRegistry.find(id)!!.note!!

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
    fun statusesMatchWhatIsBuiltAfterPhase4() {
        assertEquals(
            listOf(1, 2, 3, 4, 5, 8, 9, 10, 11, 12, 14, 15, 16, 17, 24, 25, 37, 39, 40),
            idsWith(FeatureStatus.PARTIAL)
        )
        assertEquals(listOf(13, 36), idsWith(FeatureStatus.REQUIRES_CONFIGURATION))
        assertEquals(23, idsWith(FeatureStatus.PLANNED).size)
    }

    @Test
    fun nothingIsMarkedImplementedBecauseNothingIsVerifiedOnADevice() {
        assertTrue(idsWith(FeatureStatus.IMPLEMENTED).isEmpty())
    }

    @Test
    fun everyFeatureThatIsNotPlannedExplainsWhatWorks() {
        FeatureRegistry.all
            .filter { it.status != FeatureStatus.PLANNED }
            .forEach { assertTrue("Feature ${it.id} needs a note", !it.note.isNullOrBlank()) }
    }

    @Test
    fun voiceFeaturesAdmitTheyAreUnverifiedAndNameTheirLimits() {
        listOf(9, 10, 11, 12, 25).forEach { id ->
            val text = note(id)
            assertTrue("Feature $id should say it is unverified", text.contains("Not yet verified"))
            assertTrue("Feature $id should name a gap", text.contains("Not built") || text.contains("not a dedicated"))
        }
    }

    @Test
    fun phase4FeaturesAdmitTheyAreUnverifiedAndNameTheirLimits() {
        listOf(8, 14, 15, 16, 17, 37).forEach { id ->
            val text = note(id)
            assertTrue("Feature $id should say it is unverified", text.contains("Not yet verified"))
            assertTrue("Feature $id should name a gap", text.contains("Not built"))
        }
    }

    @Test
    fun theWakeWordFeatureDoesNotClaimToBeAnEngine() {
        assertTrue(note(11).contains("not a dedicated wake-word engine"))
        assertEquals(FeatureStatus.PARTIAL, FeatureRegistry.find(11)!!.status)
    }

    @Test
    fun guestModeDoesNotClaimToBeASecurityBoundary() {
        val text = note(17)
        assertTrue(text.contains("security boundary"))
        assertTrue(text.contains("does not protect"))
        assertTrue(text.contains("guests use your AI account"))
    }

    @Test
    fun memoryAdmitsItNeverSavesOnItsOwnAndThatNotesAreSentToTheProvider() {
        val text = note(15)
        assertTrue(text.contains("never saves on its own"))
        assertTrue(text.contains("sent to your AI provider"))
    }

    @Test
    fun personalityAdmitsItIsOnlyPromptText() {
        assertTrue(note(8).contains("follows them well but not perfectly"))
        assertTrue(note(37).contains("depend on the model"))
    }

    @Test
    fun webSearchIsNotClaimedAndSaysWhy() {
        val search = FeatureRegistry.find(35)!!
        assertEquals(FeatureStatus.PLANNED, search.status)
        assertTrue(search.note!!.contains("not been chosen"))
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
            legacy.containsMatchIn(it.title) ||
                legacy.containsMatchIn(it.summary) ||
                legacy.containsMatchIn(it.note.orEmpty())
        })
    }
}
