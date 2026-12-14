package com.zelnix.ai.domain.profile

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompositeProfileDataCleanerTest {

    private class Recording(
        private val name: String,
        private val log: MutableList<String>,
        private val result: DataResult<Unit> = DataResult.Ok(Unit)
    ) : ProfileDataCleaner {
        override suspend fun purge(profile: ProfileId): DataResult<Unit> {
            log.add("$name:${profile.name}")
            return result
        }
    }

    private val log = mutableListOf<String>()

    @Test
    fun everyCleanerRunsInOrder() {
        val cleaner = CompositeProfileDataCleaner(listOf(Recording("a", log), Recording("b", log)))

        assertTrue(runBlocking { cleaner.purge(ProfileId.GUEST) } is DataResult.Ok)

        assertEquals(listOf("a:GUEST", "b:GUEST"), log)
    }

    @Test
    fun aFailureDoesNotStopTheOthersAndTheFirstFailureIsReported() {
        val cleaner = CompositeProfileDataCleaner(
            listOf(
                Recording("a", log),
                Recording("b", log, DataResult.Failed("first problem")),
                Recording("c", log, DataResult.Failed("second problem")),
                Recording("d", log)
            )
        )

        val result = runBlocking { cleaner.purge(ProfileId.GUEST) }

        assertEquals("first problem", (result as DataResult.Failed).message)
        assertEquals(listOf("a:GUEST", "b:GUEST", "c:GUEST", "d:GUEST"), log)
    }

    @Test
    fun aCleanerThatThrowsIsReportedAndTheOthersStillRun() {
        val throwing = object : ProfileDataCleaner {
            override suspend fun purge(profile: ProfileId): DataResult<Unit> =
                throw IllegalStateException("boom")
        }
        val cleaner = CompositeProfileDataCleaner(listOf(throwing, Recording("after", log)))

        val result = runBlocking { cleaner.purge(ProfileId.GUEST) }

        assertTrue(result is DataResult.Failed)
        assertEquals(listOf("after:GUEST"), log)
    }

    @Test
    fun noCleanersIsASuccess() {
        assertTrue(runBlocking { CompositeProfileDataCleaner(emptyList()).purge(ProfileId.GUEST) } is DataResult.Ok)
    }
}
