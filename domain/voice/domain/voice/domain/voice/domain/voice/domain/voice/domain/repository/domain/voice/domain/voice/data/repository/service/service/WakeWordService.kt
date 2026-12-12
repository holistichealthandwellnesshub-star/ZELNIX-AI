package com.zelnix.ai.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.zelnix.ai.ZelnixApplication
import com.zelnix.ai.domain.voice.WakeRunnerStatus
import com.zelnix.ai.domain.voice.WakeWordRunner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground microphone service for wake-word listening. It always shows a notification with a
 * Stop button, is never restarted by the system, and must be started while the app is on screen
 * with the microphone permission granted. All logic lives in [WakeWordRunner].
 */
class WakeWordService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var runJob: Job? = null
    private var statusJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            shutdown()
            return START_NOT_STICKY
        }

        val runner = (application as ZelnixApplication).container.wakeWordRunner
        WakeNotifications.ensureChannel(this)
        try {
            ServiceCompat.startForeground(
                this,
                WakeNotifications.NOTIFICATION_ID,
                WakeNotifications.build(this, WakeNotifications.WAITING_TEXT),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } catch (e: Exception) {
            // Missing microphone permission, or Android does not allow a microphone service right now.
            runner.markStartFailed(
                "Listening could not start because Android did not allow a microphone service. " +
                    "Open the app and try again while it is on screen."
            )
            stopSelf()
            return START_NOT_STICKY
        }

        if (runJob?.isActive != true) beginRunning(runner)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun beginRunning(runner: WakeWordRunner) {
        statusJob = scope.launch { runner.status.collect { updateNotification(it) } }
        runJob = scope.launch {
            var endedOnItsOwn = false
            try {
                runner.run()
                endedOnItsOwn = true
            } finally {
                if (endedOnItsOwn) {
                    WakeNotifications.postStopped(
                        this@WakeWordService,
                        runner.status.value.message ?: "Wake word listening stopped."
                    )
                }
                shutdown()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun updateNotification(status: WakeRunnerStatus) {
        val text = when (status.phase) {
            WakeRunnerStatus.Phase.WAITING ->
                listOfNotNull(WakeNotifications.WAITING_TEXT, status.message).joinToString("\n")
            WakeRunnerStatus.Phase.CONVERSING -> "Talking with you..."
            WakeRunnerStatus.Phase.STOPPED -> return
        }
        val manager = NotificationManagerCompat.from(this)
        if (manager.areNotificationsEnabled()) {
            manager.notify(WakeNotifications.NOTIFICATION_ID, WakeNotifications.build(this, text))
        }
    }

    private fun shutdown() {
        runJob?.cancel()
        statusJob?.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val ACTION_STOP = "com.zelnix.ai.action.STOP_WAKE_WORD"
    }
}
