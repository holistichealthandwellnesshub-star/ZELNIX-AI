package com.zelnix.ai.domain.profile

import com.zelnix.ai.domain.model.DataResult
import com.zelnix.ai.domain.model.profile.ProfileId
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Owns the active profile. [current] is null only while the saved profile is being read, so
 * nothing can read or write data before the app knows whose data it is.
 *
 * Guest data is deleted when a guest session starts, when it ends, and when the app starts as
 * Owner (in case the app was killed during a guest session). Only guest data is ever purged.
 *
 * Returning to Owner is not checked here: the screen asks for the device screen lock first.
 */
class ProfileManager(
    private val store: ActiveProfileStore,
    private val cleaner: ProfileDataCleaner,
    scope: CoroutineScope
) {
    private val _current = MutableStateFlow<ProfileId?>(null)
    val current: StateFlow<ProfileId?> = _current.asStateFlow()

    private val lock = Mutex()

    init {
        scope.launch {
            lock.withLock {
                val saved = try {
                    store.read()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ProfileId.GUEST
                }
                if (saved == ProfileId.OWNER) purgeGuest()
                _current.value = saved
            }
        }
    }

    /** Suspends until the saved profile has been read. */
    suspend fun awaitProfile(): ProfileId = current.filterNotNull().first()

    /** Cleans old guest data, then switches. The Owner's data stays on the phone, hidden from the guest. */
    suspend fun enterGuest(): DataResult<Unit> {
        awaitProfile()
        return lock.withLock {
            if (_current.value == ProfileId.GUEST) return@withLock DataResult.Ok(Unit)
            if (purgeGuest() is DataResult.Failed) {
                return@withLock DataResult.Failed("Could not prepare a clean guest session.")
            }
            if (store.write(ProfileId.GUEST) is DataResult.Failed) {
                return@withLock DataResult.Failed("Could not switch to guest mode.")
            }
            _current.value = ProfileId.GUEST
            DataResult.Ok(Unit)
        }
    }

    /** Switches back to Owner and then deletes the guest session. A failed cleanup is retried later. */
    suspend fun exitGuest(): DataResult<Unit> {
        awaitProfile()
        return lock.withLock {
            if (_current.value == ProfileId.OWNER) return@withLock DataResult.Ok(Unit)
            if (store.write(ProfileId.OWNER) is DataResult.Failed) {
                return@withLock DataResult.Failed("Could not switch back to owner mode.")
            }
            _current.value = ProfileId.OWNER
            purgeGuest()
            DataResult.Ok(Unit)
        }
    }

    private suspend fun purgeGuest(): DataResult<Unit> = try {
        cleaner.purge(ProfileId.GUEST)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DataResult.Failed("Could not delete guest data.")
    }
}
