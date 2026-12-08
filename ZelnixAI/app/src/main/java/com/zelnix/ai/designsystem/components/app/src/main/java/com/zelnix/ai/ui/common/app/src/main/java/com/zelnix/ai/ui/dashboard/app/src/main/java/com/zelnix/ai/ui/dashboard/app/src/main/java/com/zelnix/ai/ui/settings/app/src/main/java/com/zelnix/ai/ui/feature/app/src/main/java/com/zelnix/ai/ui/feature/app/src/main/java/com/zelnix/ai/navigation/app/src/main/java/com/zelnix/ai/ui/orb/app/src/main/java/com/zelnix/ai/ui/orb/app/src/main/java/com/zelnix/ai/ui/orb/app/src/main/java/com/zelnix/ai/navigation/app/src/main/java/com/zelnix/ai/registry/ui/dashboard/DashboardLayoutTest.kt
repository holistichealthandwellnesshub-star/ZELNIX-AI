package com.zelnix.ai.ui.dashboard

import com.zelnix.ai.registry.FeatureRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardLayoutTest {

    private val tiles = DashboardLayout.sections.flatMap { it.tiles }

    @Test
    fun hasFiveSectionsAnd36Tiles() {
        assertEquals(5, DashboardLayout.sections.size)
        assertEquals(36, tiles.size)
    }

    @Test
    fun everyTilePointsToAnExistingFeature() {
        tiles.forEach { tile ->
            assertNotNull("Missing feature ${tile.featureId} for ${tile.title}", FeatureRegistry.find(tile.featureId))
        }
    }

    @Test
    fun tileTitlesAreNotBlank() {
        assertTrue(tiles.all { it.title.isNotBlank() })
    }

    @Test
    fun noLegacyBrandingInTiles() {
        val legacy = Regex("\\b(yasmin|sara)\\b", RegexOption.IGNORE_CASE)
        assertTrue(tiles.none { legacy.containsMatchIn(it.title) })
    }
}
