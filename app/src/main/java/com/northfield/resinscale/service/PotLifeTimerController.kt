package com.northfield.resinscale.service

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.northfield.resinscale.data.local.PreferencesRepository
import com.northfield.resinscale.domain.model.TimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PotLifeTimerController(
    context: Context,
    private val prefsRepo: PreferencesRepository? = null,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private var tickJob: Job? = null
    private var warnedGel = false

    fun startTimer(batchName: String, durationMinutes: Int) {
        val totalSec = (durationMinutes * 60).coerceAtLeast(60)
        val targetEpoch = System.currentTimeMillis() + (totalSec * 1000L)
        warnedGel = false

        _timerState.value = TimerState(
            isRunning = true,
            batchName = batchName.ifBlank { "Epoxy Pour" },
            remainingSeconds = totalSec,
            totalSeconds = totalSec,
            targetEpochMs = targetEpoch,
            isGelWarning = false,
            isCompleted = false,
        )

        startForegroundNotificationService()
        launchTickLoop()
        scope.launch {
            prefsRepo?.saveActiveTimer(
                batchName = _timerState.value.batchName,
                totalSeconds = totalSec,
                targetEpochMs = targetEpoch,
            )
        }
    }

    fun restoreFromSaved(batchName: String, totalSeconds: Int, targetEpochMs: Long) {
        if (targetEpochMs <= 0L || totalSeconds <= 0) return
        val remaining = ((targetEpochMs - System.currentTimeMillis()) / 1000L).toInt()
        if (remaining <= 0) {
            scope.launch { prefsRepo?.clearActiveTimer() }
            return
        }
        _timerState.value = TimerState(
            isRunning = true,
            batchName = batchName.ifBlank { "Epoxy Pour" },
            remainingSeconds = remaining,
            totalSeconds = totalSeconds.coerceAtLeast(remaining),
            targetEpochMs = targetEpochMs,
            isGelWarning = remaining <= (totalSeconds * 0.2f).toInt().coerceAtLeast(60),
            isCompleted = false,
        )
        launchTickLoop()
    }

    fun extendFiveMinutes() {
        val current = _timerState.value
        if (!current.isRunning && !current.isCompleted) return
        val extraSec = 300
        val newRemaining = current.remainingSeconds + extraSec
        val newTotal = (current.totalSeconds + extraSec).coerceAtLeast(newRemaining)
        val newTarget = System.currentTimeMillis() + (newRemaining * 1000L)
        warnedGel = false
        _timerState.value = current.copy(
            isRunning = true,
            remainingSeconds = newRemaining,
            totalSeconds = newTotal,
            targetEpochMs = newTarget,
            isGelWarning = false,
            isCompleted = false,
        )
        startForegroundNotificationService()
        if (tickJob?.isActive != true) {
            launchTickLoop()
        }
        scope.launch {
            prefsRepo?.saveActiveTimer(
                batchName = current.batchName,
                totalSeconds = newTotal,
                targetEpochMs = newTarget,
            )
        }
    }

    fun markPoured() {
        tickJob?.cancel()
        tickJob = null
        _timerState.value = TimerState()
        runCatching {
            appContext.stopService(Intent(appContext, PotLifeTimerService::class.java))
        }
        scope.launch { prefsRepo?.clearActiveTimer() }
    }

    private fun launchTickLoop() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (_timerState.value.isRunning) {
                val state = _timerState.value
                val remaining = ((state.targetEpochMs - System.currentTimeMillis()) / 1000L)
                    .toInt()
                    .coerceAtLeast(0)
                val gelThreshold = (state.totalSeconds * 0.2f).toInt().coerceAtLeast(60)
                val isGel = remaining in 1..gelThreshold
                if (isGel && !warnedGel) {
                    warnedGel = true
                    triggerHapticPulse()
                }
                if (remaining == 0) {
                    triggerHapticPulse()
                    _timerState.update {
                        it.copy(
                            isRunning = false,
                            remainingSeconds = 0,
                            isGelWarning = true,
                            isCompleted = true,
                        )
                    }
                    PotLifeTimerService.updateNotification(appContext, _timerState.value)
                } else {
                    _timerState.update {
                        it.copy(
                            remainingSeconds = remaining,
                            isGelWarning = isGel,
                        )
                    }
                    if (remaining % 15 == 0) {
                        PotLifeTimerService.updateNotification(appContext, _timerState.value)
                    }
                    delay(1000L)
                }
            }
        }
    }

    private fun startForegroundNotificationService() {
        runCatching {
            val intent = Intent(appContext, PotLifeTimerService::class.java)
            ContextCompat.startForegroundService(appContext, intent)
        }
    }

    private fun triggerHapticPulse() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 180, 100, 260), -1),
            )
        }
    }
}
