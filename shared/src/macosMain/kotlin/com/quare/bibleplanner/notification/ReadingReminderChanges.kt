package com.quare.bibleplanner.notification

import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatform
import kotlin.time.Duration.Companion.seconds

// Why: the Mac app waits here before it quits, and never for long: a change that hangs must not keep it open.
object ReadingReminderChanges {
    private val scope = CoroutineScope(Dispatchers.Main)
    private val longestWait = 2.seconds

    fun whenSaved(onSaved: () -> Unit) {
        scope.launch {
            withTimeoutOrNull(longestWait) {
                KoinPlatform.getKoinOrNull()?.getOrNull<PlannedReadingReminderScheduler>()?.awaitChanges()
            }
            onSaved()
        }
    }
}
