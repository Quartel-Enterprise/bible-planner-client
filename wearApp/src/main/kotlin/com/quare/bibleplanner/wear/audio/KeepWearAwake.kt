package com.quare.bibleplanner.wear.audio

import android.content.Context
import android.os.PowerManager
import androidx.core.content.getSystemService
import com.quare.bibleplanner.core.watch.domain.audio.KeepWatchAwake
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class KeepWearAwake(
    context: Context,
) : KeepWatchAwake {
    private val awakeTime: Duration = 30.seconds
    private val wakeLock = checkNotNull(context.getSystemService<PowerManager>())
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
        .apply { setReferenceCounted(false) }

    override fun invoke() {
        wakeLock.acquire(awakeTime.inWholeMilliseconds)
    }

    private companion object {
        const val WAKE_LOCK_TAG = "BiblePlanner:NextEpisode"
    }
}
