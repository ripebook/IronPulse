package com.example.gym.core.util

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.example.gym.domain.model.ActiveWorkoutSnapshot
import com.example.gym.domain.model.TimerAction
import com.example.gym.domain.model.TimerState
import com.example.gym.domain.model.TimerStatus
import com.example.gym.domain.model.WorkoutTimerReducer
import com.example.gym.domain.model.applyTimerProgress
import com.example.gym.domain.model.isEntireWorkoutProcessed
import com.example.gym.domain.model.withCompletionDispatched
import com.example.gym.domain.model.withTimer
import com.example.gym.domain.repository.ActiveWorkoutRepository
import com.example.gym.domain.repository.RepositoryResult
import com.example.gym.domain.usecase.WorkoutCompletionCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.context.GlobalContext

class WorkoutTimerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var activeWorkoutRepository: ActiveWorkoutRepository
    private lateinit var completionCoordinator: WorkoutCompletionCoordinator
    private val terminalMutex = Mutex()
    private var tickerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    @Volatile
    private var appVisible = true
    private var foregroundStarted = false
    private var completionAttemptedFor: String? = null
    private var lastCountdownKey: String? = null

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
        val koin = GlobalContext.get()
        activeWorkoutRepository = koin.get()
        completionCoordinator = koin.get()
        appVisible = GymContextInitProvider.isAppInForeground()
        scope.launch {
            activeWorkoutRepository.observe().collect { snapshot ->
                updateExecutionMode(snapshot)
            }
        }
        startTicker()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_VISIBILITY -> {
                applyAppVisibility(intent.getBooleanExtra(EXTRA_VISIBLE, true))
            }
        }
        updateExecutionMode(activeWorkoutRepository.observe().value)
        startTicker()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        releaseWakeLock()
        scope.cancel()
        if (activeInstance === this) activeInstance = null
        super.onDestroy()
    }

    @Synchronized
    private fun applyAppVisibility(visible: Boolean) {
        appVisible = visible
        updateExecutionMode(activeWorkoutRepository.observe().value)
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (currentCoroutineContext().isActive) {
                val snapshot = activeWorkoutRepository.observe().value
                val timer = snapshot?.timerState
                if (snapshot == null || timer == null) {
                    delay(1_000L)
                    continue
                }
                if (timer.status == TimerStatus.RUNNING) {
                    playCountdownIfNeeded(timer.currentPhase?.id, timer.remainingSeconds(currentTimeMillis()))
                    reconcile(snapshot)
                } else if (timer.status == TimerStatus.COMPLETED) {
                    handleTerminal(snapshot)
                }
                delay(1_000L)
            }
        }
    }

    private suspend fun reconcile(snapshot: ActiveWorkoutSnapshot) {
        val initialTimer = snapshot.timerState ?: return
        val preview = WorkoutTimerReducer.reduce(initialTimer, TimerAction.Tick, currentTimeMillis())
        if (preview == initialTimer) return
        var previous = initialTimer
        var current = preview
        var transitioned = false
        val result = activeWorkoutRepository.update(snapshot.sessionId) { latest ->
            val latestTimer = latest.timerState ?: return@update latest
            previous = latestTimer
            current = WorkoutTimerReducer.reduce(latestTimer, TimerAction.Tick, currentTimeMillis())
            if (current == latestTimer) return@update latest
            transitioned = true
            latest.applyTimerProgress(previous, current, currentTimeMillis())
        }
        if (result !is RepositoryResult.Success) {
            releaseWakeLock()
            return
        }
        if (!transitioned) return
        val updated = result.value
        if (
            current.completedPhaseIds != previous.completedPhaseIds &&
            current.status != TimerStatus.COMPLETED &&
            appVisible
        ) {
            SoundPlayer.playSound(SoundType.COMPLETION)
        }
        if (current.status == TimerStatus.COMPLETED) {
            handleTerminal(updated)
        }
    }

    private suspend fun handleTerminal(snapshot: ActiveWorkoutSnapshot) = terminalMutex.withLock {
        val latest = activeWorkoutRepository.observe().value
            ?.takeIf { it.sessionId == snapshot.sessionId }
            ?: return@withLock
        val timer = latest.timerState ?: return@withLock
        if (timer.status != TimerStatus.COMPLETED) return@withLock
        var terminalSnapshot = latest
        if (!timer.completionDispatched) {
            var claimed = false
            val marked = activeWorkoutRepository.update(latest.sessionId) { current ->
                val currentTimer = current.timerState
                if (currentTimer?.status == TimerStatus.COMPLETED && !currentTimer.completionDispatched) {
                    claimed = true
                    current.withCompletionDispatched(currentTimeMillis())
                } else {
                    current
                }
            }
            if (marked !is RepositoryResult.Success) {
                releaseWakeLock()
                return@withLock
            }
            terminalSnapshot = marked.value
            if (claimed) {
                val language = language()
                val title = if (terminalSnapshot is com.example.gym.domain.model.CardioWorkoutSnapshot) {
                    if (language == "en") "Cardio workout" else "Entrenamiento de cardio"
                } else {
                    timer.sequence.phases.lastOrNull()?.title?.resolve(language) ?: terminalSnapshot.routineName
                }
                dispatchCompletionEffect(terminalSnapshot.sessionId, title, language)
            }
        }
        if (completionAttemptedFor == terminalSnapshot.sessionId) return@withLock
        completionAttemptedFor = terminalSnapshot.sessionId
        if (terminalSnapshot.isEntireWorkoutProcessed()) {
            completionCoordinator.complete(terminalSnapshot)
        } else {
            activeWorkoutRepository.update(terminalSnapshot.sessionId) {
                it.withTimer(null, currentTimeMillis())
            }
        }
    }

    @Synchronized
    private fun updateExecutionMode(snapshot: ActiveWorkoutSnapshot?) {
        val timer = snapshot?.timerState
        if (timer == null || timer.status in setOf(TimerStatus.COMPLETED, TimerStatus.CANCELLED)) {
            releaseWakeLock()
            leaveForeground()
            if (snapshot == null || timer == null) stopSelf()
            return
        }
        completionAttemptedFor = null
        if (appVisible) {
            releaseWakeLock()
            leaveForeground()
            TimerNotificationManager.cancelAll(this)
        } else {
            try {
                enterForeground(snapshot, timer)
                releaseWakeLock()
                if (timer.status == TimerStatus.RUNNING) {
                    acquireWakeLock(timer.sequenceRemainingMillis(currentTimeMillis()))
                }
            } catch (error: RuntimeException) {
                releaseWakeLock()
                println("IronPulse timer execution error: ${error.message}")
                if (!foregroundStarted) stopSelf()
            }
        }
    }

    @Synchronized
    private fun dispatchCompletionEffect(sessionId: String, title: String, language: String) {
        if (appVisible) {
            SoundPlayer.playSound(SoundType.COMPLETION)
        } else {
            leaveForeground()
            TimerNotificationManager.showCompleted(this, sessionId, title, language)
        }
    }

    @Synchronized
    private fun enterForeground(snapshot: ActiveWorkoutSnapshot, timer: TimerState) {
        val notification = TimerNotificationManager.buildActive(this, snapshot, timer, language())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                TimerNotificationManager.ACTIVE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(TimerNotificationManager.ACTIVE_NOTIFICATION_ID, notification)
        }
        foregroundStarted = true
    }

    @Synchronized
    private fun leaveForeground() {
        if (!foregroundStarted) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        foregroundStarted = false
        notificationManager().cancel(TimerNotificationManager.ACTIVE_NOTIFICATION_ID)
    }

    @Synchronized
    private fun acquireWakeLock(remainingMillis: Long) {
        val current = wakeLock
        if (current?.isHeld == true) return
        val manager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "IronPulse:WorkoutTimer").apply {
            setReferenceCounted(false)
            acquire(remainingMillis.coerceAtLeast(1_000L) + 60_000L)
        }
    }

    private fun TimerState.sequenceRemainingMillis(nowMillis: Long): Long {
        val future = sequence.phases
            .drop(phaseIndex + 1)
            .sumOf { it.durationSeconds * 1_000L }
        return remainingMillis(nowMillis) + future
    }

    @Synchronized
    private fun releaseWakeLock() {
        val current = wakeLock
        if (current?.isHeld == true) current.release()
        wakeLock = null
    }

    private fun playCountdownIfNeeded(phaseId: String?, remainingSeconds: Int) {
        if (!appVisible || phaseId == null || remainingSeconds !in 1..3) return
        val key = "$phaseId:$remainingSeconds"
        if (key != lastCountdownKey) {
            lastCountdownKey = key
            SoundPlayer.playSound(SoundType.COUNTDOWN)
        }
    }

    private fun language(): String = getStringData("app_language") ?: "es"

    private fun notificationManager() =
        getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

    @Synchronized
    private fun stopRuntime() {
        releaseWakeLock()
        leaveForeground()
        TimerNotificationManager.cancelAll(this)
        stopSelf()
    }

    companion object {
        private const val ACTION_ENSURE = "com.example.gym.timer.ENSURE"
        private const val ACTION_VISIBILITY = "com.example.gym.timer.VISIBILITY"
        private const val EXTRA_VISIBLE = "visible"
        @Volatile
        private var activeInstance: WorkoutTimerService? = null

        fun ensureRunning(context: Context?) {
            val running = activeInstance
            if (running != null) {
                running.updateExecutionMode(running.activeWorkoutRepository.observe().value)
                return
            }
            val appContext = context?.applicationContext ?: return
            startService(
                appContext,
                Intent(appContext, WorkoutTimerService::class.java).setAction(ACTION_ENSURE),
                foreground = !GymContextInitProvider.isAppInForeground()
            )
        }

        fun setAppVisible(context: Context?, visible: Boolean) {
            val running = activeInstance
            if (running != null) {
                running.applyAppVisibility(visible)
                return
            }
            val appContext = context?.applicationContext ?: return
            val active = GlobalContext.get().get<ActiveWorkoutRepository>().observe().value
            if (active?.timerState == null) return
            startService(
                appContext,
                Intent(appContext, WorkoutTimerService::class.java)
                    .setAction(ACTION_VISIBILITY)
                    .putExtra(EXTRA_VISIBLE, visible),
                foreground = !visible
            )
        }

        fun stop(context: Context?) {
            val running = activeInstance
            if (running != null) {
                running.stopRuntime()
                return
            }
            val appContext = context?.applicationContext ?: return
            appContext.stopService(Intent(appContext, WorkoutTimerService::class.java))
        }

        private fun startService(context: Context, intent: Intent, foreground: Boolean) {
            try {
                if (foreground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (error: RuntimeException) {
                println("IronPulse timer service start error: ${error.message}")
            }
        }
    }
}
