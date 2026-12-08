package com.quare.bibleplanner.core.chapterlistening.domain.controller

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class ListeningSleepTimer(
    private val scope: CoroutineScope,
    private val host: ListeningSleepTimerHost,
    private val trackSleepTimerEnded: suspend (option: String) -> Unit,
) {
    private val tick: Duration = 1.seconds
    private var job: Job? = null

    // Why: the countdown only runs down while the chapter or episode plays, and pausing does not cancel it.
    fun ensureTicking(onElapsed: suspend () -> Unit) {
        if (host.sleepTimer !is ListeningSleepTimerModel.Countdown || job?.isActive == true) return
        job = scope.launch {
            while (true) {
                delay(tick)
                val timer = host.sleepTimer as? ListeningSleepTimerModel.Countdown ?: break
                if (!host.isPlaying) continue
                val remaining = timer.remaining - tick
                if (remaining > Duration.ZERO) {
                    host.setSleepTimer(timer.copy(remaining = remaining))
                    continue
                }
                host.setSleepTimer(ListeningSleepTimerModel.Off)
                onElapsed()
                break
            }
        }
    }

    // Why: a sleep timer that stops before the chapter ends means the next one would be fetched for nothing.
    fun willReachNextSegment(
        current: ListeningSessionModel,
        position: Duration,
    ): Boolean = when (val timer = host.sleepTimer) {
        ListeningSleepTimerModel.Off -> true

        ListeningSleepTimerModel.EndOfChapter -> false

        is ListeningSleepTimerModel.Countdown -> {
            val end = current.verses.lastOrNull()?.end ?: Duration.ZERO
            timer.remaining > (end - position) / host.speed.toDouble()
        }
    }

    suspend fun end(option: String) {
        trackSleepTimerEnded(option)
        host.emitSleepTimerEnded()
    }

    fun cancel() {
        job?.cancel()
    }
}
