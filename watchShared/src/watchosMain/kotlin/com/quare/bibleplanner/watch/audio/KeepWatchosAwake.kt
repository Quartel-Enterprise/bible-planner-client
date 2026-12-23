package com.quare.bibleplanner.watch.audio

import com.quare.bibleplanner.core.chapterlistening.data.service.ExpiringActivity
import com.quare.bibleplanner.core.watch.domain.audio.KeepWatchAwake
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class KeepWatchosAwake : KeepWatchAwake {
    private val awakeTime: Duration = 30.seconds
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun invoke() {
        val activity = ExpiringActivity("next episode")
        scope.launch {
            delay(awakeTime)
            activity.end()
        }
    }
}
