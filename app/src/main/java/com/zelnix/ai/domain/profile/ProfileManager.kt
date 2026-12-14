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

/** Coordinates the active profile and waits until persisted state is loaded before data access. */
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
                } catch (_: Exception) {
                    ProfileId.GUEST
                }
                if (saved == ProfileId.OWNER) purgeGuest()
                _current.value = saved
            }
        }
    }

    suspend fun awaitProfile(): ProfileId = current.filterNotNull().first()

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

    suspend fun exitGuest(): DataResult<Unit> {
        awaitProfile()
        return lock.withLock {
            if (_current.value == ProfileId.OWNER) return@withLock DataResult.Ok(Unit)
            if (store.write(ProfileId.OWNER) is DataResult.Failed) {
                return@withLock DataResult.Failed("Could not switch back to owner mode.")
            }
            _current.value = ProfileId.OWNER
            when (purgeGuest()) {
                is DataResult.Ok -> DataResult.Ok(Unit)
                is DataResult.Failed ->
                    DataResult.Failed("Switched to Owner, but could not clear the guest session data.")
            }
        }
    }

    private suspend fun purgeGuest(): DataResult<Unit> = try {
        cleaner.purge(ProfileId.GUEST)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        DataResult.Failed("Could not delete guest data.")
    }
}
